package com.concert.msa.project.domain.concert.repository;

import com.concert.msa.project.domain.concert.entity.Concert;
import com.concert.msa.project.global.enums.ConcertStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConcertRepository extends JpaRepository<Concert, Long> {

    List<Concert> findAllByStatus(ConcertStatus status);

    boolean existsByCategoryId(Long categoryId);
}
