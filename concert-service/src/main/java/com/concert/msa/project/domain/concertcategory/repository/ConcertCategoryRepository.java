package com.concert.msa.project.domain.concertcategory.repository;

import com.concert.msa.project.domain.concert.entity.ConcertCategory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConcertCategoryRepository extends JpaRepository<ConcertCategory, Long> {

    boolean existsByParentId(Long parentId);

    List<ConcertCategory> findAllByOrderByIdAsc();
}
