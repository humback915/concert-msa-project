package com.concert.msa.project.domain.reservation.entity;

import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.ReservationStatus;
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
import java.time.LocalDateTime;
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
@Table(name = "reservations")
@Getter
@DynamicInsert
@DynamicUpdate
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    Long userId;

    @Column(nullable = false)
    Long scheduleId;

    @Setter
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    ReservationStatus status;

    @Setter
    @Column(nullable = false)
    LocalDateTime expiredDate;

    @OneToMany(mappedBy = "reservation", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @BatchSize(size = 100)
    List<ReservationSeat> seats = new ArrayList<>();

    @Builder
    public Reservation(Long userId, Long scheduleId, ReservationStatus status, LocalDateTime expiredDate) {
        this.userId = userId;
        this.scheduleId = scheduleId;
        this.status = status;
        this.expiredDate = expiredDate;
    }
}
