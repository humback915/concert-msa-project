package com.concert.msa.project.domain.payment.entity;

import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.RefundStatus;
import com.concert.msa.project.global.enums.RefundType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "payment_refunds")
@Getter
@DynamicInsert
@DynamicUpdate
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentRefund extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    Payment payment;

    @Column
    Long orderItemId;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    RefundType type;

    @Column(nullable = false)
    Long refundAmount;

    @Column(length = 500)
    String reason;

    @Setter
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    RefundStatus status;

    @Column(nullable = false)
    LocalDateTime requestedDate;

    @Setter
    @Column
    LocalDateTime processedDate;

    @Builder
    public PaymentRefund(Payment payment, Long orderItemId, RefundType type, Long refundAmount,
            String reason, RefundStatus status, LocalDateTime requestedDate) {
        this.payment = payment;
        this.orderItemId = orderItemId;
        this.type = type;
        this.refundAmount = refundAmount;
        this.reason = reason;
        this.status = status;
        this.requestedDate = requestedDate;
    }
}
