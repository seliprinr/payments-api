package com.seliprin.payments.dto;

import com.seliprin.payments.domain.Payment;
import com.seliprin.payments.domain.PaymentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Pagamento e dados da cobrança Pix")
public record PaymentResponse(
        @Schema(example = "3f6c2a1e-8d4b-4c7a-9e2f-1b5d6a7c8e90") UUID id,
        @Schema(example = "E-book: Java para iniciantes") String description,
        @Schema(example = "39.90") BigDecimal amount,
        @Schema(example = "BRL") String currency,
        @Schema(example = "PENDING") PaymentStatus status,
        @Schema(example = "Maria Silva") String customerName,
        @Schema(example = "maria@example.com") String customerEmail,
        @Schema(description = "CPF mascarado", example = "***.323.418-**") String customerDocument,
        @Schema(description = "Id da transação no Pagsmile", example = "2026120401372000026") String gatewayTradeNo,
        @Schema(description = "Pix copia e cola") String qrCode,
        @Schema(description = "Página de pagamento do gateway") String payUrl,
        Instant expiresAt,
        @Schema(description = "Motivo da falha, quando status = FAILED") String failureReason,
        Instant createdAt,
        Instant updatedAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(
                p.getId(), p.getDescription(), p.getAmount(), p.getCurrency(), p.getStatus(),
                p.getCustomerName(), p.getCustomerEmail(), maskCpf(p.getCustomerDocument()),
                p.getGatewayTradeNo(), p.getQrCode(), p.getPayUrl(), p.getExpiresAt(),
                p.getFailureReason(), p.getCreatedAt(), p.getUpdatedAt());
    }

    private static String maskCpf(String cpf) {
        if (cpf == null || cpf.length() != 11) {
            return "***";
        }
        return "***.%s.%s-**".formatted(cpf.substring(3, 6), cpf.substring(6, 9));
    }
}
