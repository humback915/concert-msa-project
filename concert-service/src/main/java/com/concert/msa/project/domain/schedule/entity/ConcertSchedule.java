package com.concert.msa.project.domain.schedule.entity;

import com.concert.msa.project.domain.concert.entity.Concert;
import com.concert.msa.project.domain.seat.entity.Seat;
import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.ScheduleStatus;
import jakarta.persistence.CascadeType;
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
@Table(name = "concert_schedules")
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertSchedule extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "concert_id", nullable = false)
    Concert concert;

    @Setter
    @Column(nullable = false)
    LocalDateTime performanceDate;

    @Setter
    @Column(nullable = false)
    LocalDateTime bookingStartDate;

    @Setter
    @Column(nullable = false)
    LocalDateTime bookingEndDate;

    @Setter
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    ScheduleStatus status;

    @OneToMany(mappedBy = "schedule", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @BatchSize(size = 100)
    List<Seat> seats = new ArrayList<>();

    @Builder
    public ConcertSchedule(Concert concert, LocalDateTime performanceDate,
            LocalDateTime bookingStartDate, LocalDateTime bookingEndDate, ScheduleStatus status) {
        this.concert = concert;
        this.performanceDate = performanceDate;
        this.bookingStartDate = bookingStartDate;
        this.bookingEndDate = bookingEndDate;
        this.status = status;
    }

}
