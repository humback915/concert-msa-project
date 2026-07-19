package com.concert.msa.project.domain.venue.entity;

import com.concert.msa.project.domain.concert.entity.Concert;
import com.concert.msa.project.domain.venueseat.entity.VenueSeat;
import com.concert.msa.project.global.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "venues")
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Venue extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Setter
    @Column(nullable = false, length = 255)
    String name;

    @OneToMany(mappedBy = "venue", fetch = FetchType.LAZY)
    @BatchSize(size = 100)
    List<VenueSeat> venueSeats = new ArrayList<>();

    @OneToMany(mappedBy = "venue", fetch = FetchType.LAZY)
    @BatchSize(size = 100)
    List<Concert> concerts = new ArrayList<>();

    @Builder
    public Venue(String name) {
        this.name = name;
    }
}
