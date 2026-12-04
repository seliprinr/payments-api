package com.seliprin.payments.domain;

public enum PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    EXPIRED,
    CANCELED;

    public boolean isFinal() {
        return this != PENDING;
    }
}
