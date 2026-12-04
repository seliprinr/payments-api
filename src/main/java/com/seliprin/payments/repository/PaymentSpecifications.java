package com.seliprin.payments.repository;

import com.seliprin.payments.domain.Payment;
import com.seliprin.payments.domain.PaymentStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;

public final class PaymentSpecifications {

    private PaymentSpecifications() {}

    public static Specification<Payment> withFilters(PaymentStatus status, Instant from, Instant to) {
        return (root, query, cb) -> {
            var predicate = cb.conjunction();
            if (status != null) {
                predicate = cb.and(predicate, cb.equal(root.get("status"), status));
            }
            if (from != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicate = cb.and(predicate, cb.lessThan(root.get("createdAt"), to));
            }
            return predicate;
        };
    }
}
