package com.concert.msa.project.domain.order.entity;

import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.OrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "orders")
@Getter
@DynamicInsert
@DynamicUpdate
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    Long userId;

    @Column(nullable = false)
    Long reservationId;

    @Column(nullable = false)
    Long totalAmount;

    @Setter
    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    OrderStatus status;

    @Column
    Long discountAmount;

    @Column
    Long couponUserId;

    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @BatchSize(size = 100)
    private List<OrderItem> orderItems = new ArrayList<>();

    @Builder
    public Order(Long userId, Long reservationId, Long totalAmount, OrderStatus status,
            Long discountAmount, Long couponUserId) {
        this.userId = userId;
        this.reservationId = reservationId;
        this.totalAmount = totalAmount;
        this.status = status;
        this.discountAmount = discountAmount;
        this.couponUserId = couponUserId;
    }

}
