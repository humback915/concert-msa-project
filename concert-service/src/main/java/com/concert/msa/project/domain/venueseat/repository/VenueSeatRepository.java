package com.concert.msa.project.domain.venueseat.repository;

import com.concert.msa.project.domain.venueseat.entity.VenueSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VenueSeatRepository extends JpaRepository<VenueSeat, Long> {

}
