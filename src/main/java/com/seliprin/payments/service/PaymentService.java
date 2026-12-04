package com.seliprin.payments.service;

import com.seliprin.payments.domain.Payment;
import com.seliprin.payments.domain.PaymentStatus;
import com.seliprin.payments.dto.CreatePaymentRequest;
import com.seliprin.payments.exception.PaymentNotFoundException;
import com.seliprin.payments.integration.pagsmile.PagsmileClient;
import com.seliprin.payments.integration.pagsmile.PagsmileDtos.PayResponse;
import com.seliprin.payments.integration.pagsmile.PagsmileDtos.QueryResponse;
import com.seliprin.payments.integration.pagsmile.PagsmileException;
import com.seliprin.payments.integration.pagsmile.PagsmileStatusMapper;
import com.seliprin.payments.repository.PaymentRepository;
import com.seliprin.payments.repository.PaymentSpecifications;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository repository;
    private final PagsmileClient pagsmile;

    public PaymentService(PaymentRepository repository, PagsmileClient pagsmile) {
        this.repository = repository;
        this.pagsmile = pagsmile;
    }

    public Payment create(CreatePaymentRequest request) {
        Payment payment = Payment.create(
                request.description().trim(),
                request.amount(),
                request.customerName().trim(),
                request.customerEmail().trim().toLowerCase(),
                request.customerDocument());

        // 1) Grava PENDING antes de chamar o gateway: nada se perde se a chamada falhar
        payment = repository.save(payment);
        log.info("Payment created id={} amount={}", payment.getId(), payment.getAmount());

        // 2) Chama o gateway FORA de transação de banco
        try {
            PayResponse response = pagsmile.createPixCharge(payment);
            Instant expiresAt = response.expiredSeconds() != null
                    ? Instant.now().plusSeconds(response.expiredSeconds())
                    : null;
            payment.registerGatewayCharge(response.tradeNo(), response.qrCode(), response.payUrl(), expiresAt);
            applyGatewayStatus(payment, response.tradeStatus());
        } catch (PagsmileException e) {
            payment.markFailed(e.getMessage());
            repository.save(payment);
            throw e;
        }

        // 3) Grava o resultado
        return repository.save(payment);
    }

    @Transactional(readOnly = true)
    public Payment findById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<Payment> list(PaymentStatus status, Instant from, Instant to, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return repository.findAll(PaymentSpecifications.withFilters(status, from, to), pageable);
    }

    public Payment syncStatus(UUID id) {
        Payment payment = findById(id);
        if (payment.getStatus().isFinal()) {
            return payment; // estado final não muda: nem consulta o gateway
        }
        QueryResponse response = pagsmile.query(payment);
        applyGatewayStatus(payment, response.tradeStatus());
        return repository.save(payment);
    }

    private void applyGatewayStatus(Payment payment, String gatewayStatus) {
        PagsmileStatusMapper.toPaymentStatus(gatewayStatus).ifPresentOrElse(
                status -> {
                    switch (status) {
                        case PAID -> payment.markPaid();
                        case FAILED -> payment.markFailed("Recusado pelo gateway: " + gatewayStatus);
                        case EXPIRED -> payment.markExpired();
                        case CANCELED -> payment.cancel();
                        case PENDING -> { /* continua aguardando */ }
                    }
                },
                () -> log.warn("Unknown Pagsmile status={} paymentId={}", gatewayStatus, payment.getId()));
    }
}