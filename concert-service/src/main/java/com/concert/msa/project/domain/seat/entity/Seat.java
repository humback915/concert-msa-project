package com.concert.msa.project.domain.seat.entity;

import com.concert.msa.project.domain.schedule.entity.ConcertSchedule;
import com.concert.msa.project.domain.venueseat.entity.VenueSeat;
import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.SeatStatus;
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
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "seats")
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Seat extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    ConcertSchedule schedule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_seat_id", nullable = false)
    VenueSeat venueSeat;

    @Setter
    @Column(nullable = false)
    Long price;

    @Setter
    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    SeatStatus status;

    @Builder
    public Seat(ConcertSchedule schedule, VenueSeat venueSeat, Long price, SeatStatus status) {
        this.schedule = schedule;
        this.venueSeat = venueSeat;
        this.price = price;
        this.status = status;
    }
}
