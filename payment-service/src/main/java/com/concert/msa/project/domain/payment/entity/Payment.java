package com.concert.msa.project.domain.payment.entity;

import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.PaymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "payments")
@Getter
@DynamicInsert
@DynamicUpdate
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    Long orderId;

    @Column(nullable = false, unique = true)
    String orderNumber;

    @Column(nullable = false, unique = true)
    String paymentKey;

    @Column(nullable = false)
    Long totalAmount;

    @Setter
    @Column(nullable = false)
    Long refundedAmount;

    @Setter
    @Column(length = 50)
    String method;

    @Setter
    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    PaymentStatus status;

    @Builder
    public Payment(Long orderId, String orderNumber, String paymentKey, Long totalAmount, Long refundedAmount,
            String method, PaymentStatus status) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.paymentKey = paymentKey;
        this.totalAmount = totalAmount;
        this.refundedAmount = refundedAmount != null ? refundedAmount : 0L;
        this.method = method;
        this.status = status;
    }
}
