package com.concert.msa.project.domain.venueseat.entity;

import com.concert.msa.project.domain.venue.entity.Venue;
import com.concert.msa.project.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "venue_seats")
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VenueSeat extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    Venue venue;

    @Setter
    @Column(nullable = false, length = 50)
    String section;

    @Setter
    @Column(nullable = false, length = 10)
    String seatRow;

    @Setter
    @Column(nullable = false, length = 10)
    String seatNumber;

    @Builder
    public VenueSeat(Venue venue, String section, String seatRow, String seatNumber) {
        this.venue = venue;
        this.section = section;
        this.seatRow = seatRow;
        this.seatNumber = seatNumber;
    }
}
