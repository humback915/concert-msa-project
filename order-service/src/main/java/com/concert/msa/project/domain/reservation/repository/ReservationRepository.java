package com.concert.msa.project.domain.reservation.repository;

import com.concert.msa.project.domain.reservation.entity.Reservation;
import com.concert.msa.project.global.enums.ReservationStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByUserIdAndScheduleIdAndStatus(Long userId, Long scheduleId, ReservationStatus status);

    @Query("SELECT r.id FROM Reservation r WHERE r.status = :status AND r.expiredDate < :expiredDate")
    List<Long> findIdsByStatusAndExpiredDateBefore(ReservationStatus status, LocalDateTime expiredDate);
}
