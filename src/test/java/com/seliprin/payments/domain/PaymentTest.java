package com.seliprin.payments.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentTest {

    private Payment newPayment() {
        return Payment.create("E-book", new BigDecimal("39.90"), "Maria", "maria@example.com", "11032341882");
    }

    @Test
    void createsPendingPaymentWithIdAndBrlCurrency() {
        Payment payment = newPayment();

        assertThat(payment.getId()).isNotNull();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.getCurrency()).isEqualTo("BRL");
    }

    @Test
    void movesFromPendingToPaid() {
        Payment payment = newPayment();

        payment.markPaid();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void storesReasonWhenMarkedAsFailed() {
        Payment payment = newPayment();

        payment.markFailed("CPF inválido");

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.getFailureReason()).isEqualTo("CPF inválido");
    }

    @Test
    void repeatingTheSameTransitionIsIdempotent() {
        Payment payment = newPayment();
        payment.markPaid();

        payment.markPaid();

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void rejectsLeavingAFinalStatus() {
        Payment payment = newPayment();
        payment.markPaid();

        assertThatThrownBy(payment::cancel)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PAID");
    }
}
