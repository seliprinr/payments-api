package com.seliprin.payments.integration.pagsmile;

import com.seliprin.payments.domain.PaymentStatus;

import java.util.Optional;

public final class PagsmileStatusMapper {

    private PagsmileStatusMapper() {}

    public static Optional<PaymentStatus> toPaymentStatus(String tradeStatus) {
        if (tradeStatus == null) {
            return Optional.empty();
        }
        return switch (tradeStatus.toUpperCase()) {
            case "PROCESSING", "RISK_CONTROLLING" -> Optional.of(PaymentStatus.PENDING);
            case "SUCCESS" -> Optional.of(PaymentStatus.PAID);
            case "REFUSED", "FAILED" -> Optional.of(PaymentStatus.FAILED);
            case "EXPIRED" -> Optional.of(PaymentStatus.EXPIRED);
            case "CANCEL", "CANCELED", "CANCELLED" -> Optional.of(PaymentStatus.CANCELED);
            default -> Optional.empty();
        };
    }
}