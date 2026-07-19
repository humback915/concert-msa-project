package com.concert.msa.project.domain.schedule.repository;

import com.concert.msa.project.domain.schedule.entity.ConcertSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConcertScheduleRepository extends JpaRepository<ConcertSchedule, Long> {

}
