package com.seliprin.payments.service;

import com.seliprin.payments.domain.Payment;
import com.seliprin.payments.domain.PaymentStatus;
import com.seliprin.payments.dto.CreatePaymentRequest;
import com.seliprin.payments.exception.PaymentNotFoundException;
import com.seliprin.payments.integration.pagsmile.PagsmileClient;
import com.seliprin.payments.integration.pagsmile.PagsmileDtos.PayResponse;
import com.seliprin.payments.integration.pagsmile.PagsmileDtos.QueryResponse;
import com.seliprin.payments.integration.pagsmile.PagsmileException;
import com.seliprin.payments.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository repository;

    @Mock
    private PagsmileClient pagsmile;

    private PaymentService service;

    private final CreatePaymentRequest request = new CreatePaymentRequest(
            "  E-book  ", new BigDecimal("39.90"), " Maria ", " MARIA@Example.com ", "11032341882");

    @BeforeEach
    void setUp() {
        service = new PaymentService(repository, pagsmile);
        lenient().when(repository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createsPaymentAndRegistersGatewayCharge() {
        when(pagsmile.createPixCharge(any())).thenReturn(new PayResponse(
                "10000", "Success", null, null, "TRADE-1", null, "PROCESSING", "pix-code", "https://pay", 7200L));

        Payment payment = service.create(request);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.getGatewayTradeNo()).isEqualTo("TRADE-1");
        assertThat(payment.getQrCode()).isEqualTo("pix-code");
        assertThat(payment.getExpiresAt()).isNotNull();
        assertThat(payment.getDescription()).isEqualTo("E-book");
        assertThat(payment.getCustomerEmail()).isEqualTo("maria@example.com");
        verify(repository, times(2)).save(any(Payment.class));
    }

    @Test
    void marksPaymentAsFailedWhenGatewayRefuses() {
        when(pagsmile.createPixCharge(any()))
                .thenThrow(new PagsmileException("Pagamento recusado pelo gateway: cpf inválido", false, null));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(PagsmileException.class)
                .satisfies(e -> assertThat(((PagsmileException) e).isUnavailable()).isFalse());

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(repository, times(2)).save(saved.capture());
        Payment last = saved.getAllValues().get(1);
        assertThat(last.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(last.getFailureReason()).contains("cpf inválido");
    }

    @Test
    void marksPaymentAsFailedWhenGatewayIsUnavailable() {
        when(pagsmile.createPixCharge(any()))
                .thenThrow(new PagsmileException("Gateway de pagamento indisponível", true, null));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(PagsmileException.class)
                .satisfies(e -> assertThat(((PagsmileException) e).isUnavailable()).isTrue());

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(repository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues().get(1).getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void throwsNotFoundForUnknownId() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id)).isInstanceOf(PaymentNotFoundException.class);
    }

    @Test
    void syncUpdatesStatusFromGateway() {
        Payment payment = Payment.create("E-book", BigDecimal.TEN, "Maria", "m@e.com", "11032341882");
        when(repository.findById(payment.getId())).thenReturn(Optional.of(payment));
        when(pagsmile.query(payment)).thenReturn(
                new QueryResponse("10000", "Success", null, null, "TRADE-1", payment.getId().toString(), "SUCCESS"));

        Payment result = service.syncStatus(payment.getId());

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void syncSkipsGatewayWhenStatusIsFinal() {
        Payment payment = Payment.create("E-book", BigDecimal.TEN, "Maria", "m@e.com", "11032341882");
        payment.markPaid();
        when(repository.findById(payment.getId())).thenReturn(Optional.of(payment));

        Payment result = service.syncStatus(payment.getId());

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.PAID);
        verifyNoInteractions(pagsmile);
    }
}
