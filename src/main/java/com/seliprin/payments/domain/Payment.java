package com.seliprin.payments.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {
    @Id
    private UUID id;

    @Column(nullable = false, length = 128)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 160)
    private String customerEmail;

    @Column(name = "customer_document", nullable = false, length = 14)
    private String customerDocument;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "gateway_trade_no", length = 64, unique = true)
    private String gatewayTradeNo;

    @Column(name = "qr_code", columnDefinition = "TEXT")
    private String qrCode;

    @Column(name = "pay_url", columnDefinition = "TEXT")
    private String payUrl;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static Payment create(String description, BigDecimal amount, String customerName,
                                 String customerEmail, String customerDocument) {
        Payment p = new Payment();
        p.id = UUID.randomUUID();
        p.description = description;
        p.amount = amount;
        p.currency = "BRL";
        p.customerName = customerName;
        p.customerEmail = customerEmail;
        p.customerDocument = customerDocument;
        p.status = PaymentStatus.PENDING;
        return p;
    }

    public void registerGatewayCharge(String tradeNo, String qrCode, String payUrl, Instant expiresAt) {
        this.gatewayTradeNo = tradeNo;
        this.qrCode = qrCode;
        this.payUrl = payUrl;
        this.expiresAt = expiresAt;
    }

    public void markPaid()                 { transitionTo(PaymentStatus.PAID, null); }
    public void markFailed(String reason)  { transitionTo(PaymentStatus.FAILED, reason); }
    public void markExpired()              { transitionTo(PaymentStatus.EXPIRED, null); }
    public void cancel()                   { transitionTo(PaymentStatus.CANCELED, null); }

    private void transitionTo(PaymentStatus target, String reason) {
        if (this.status == target) {
            return;
        }
        if (this.status.isFinal()) {
            throw new IllegalStateException(
                    "Pagamento %s já está %s; não pode ir para %s".formatted(id, status, target));
        }
        this.status = target;
        this.failureReason = reason;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
