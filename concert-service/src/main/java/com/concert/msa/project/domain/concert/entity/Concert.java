package com.concert.msa.project.domain.concert.entity;

import com.concert.msa.project.domain.schedule.entity.ConcertSchedule;
import com.concert.msa.project.domain.venue.entity.Venue;
import com.concert.msa.project.global.entity.BaseEntity;
import com.concert.msa.project.global.enums.ConcertStatus;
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
@Table(name = "concerts")
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Concert extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    Venue venue;

    @Setter
    @Column(nullable = false, length = 255)
    String name;

    @Setter
    @Column(columnDefinition = "TEXT")
    String description;

    @Setter
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    ConcertStatus status;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    ConcertCategory category;

    @OneToMany(mappedBy = "concert", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @BatchSize(size = 100)
    List<ConcertSchedule> schedules = new ArrayList<>();

    @Builder
    public Concert(Venue venue, String name, String description, ConcertStatus status,
            ConcertCategory category) {
        this.venue = venue;
        this.name = name;
        this.description = description;
        this.status = status;
        this.category = category;
    }
}
