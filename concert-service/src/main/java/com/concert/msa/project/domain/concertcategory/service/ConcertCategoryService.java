package com.concert.msa.project.domain.concertcategory.service;

import com.concert.msa.project.domain.concertcategory.dto.response.ConcertCategoryResponse;
import com.concert.msa.project.domain.concertcategory.mapper.ConcertCategoryMapper;
import com.concert.msa.project.domain.concertcategory.repository.ConcertCategoryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConcertCategoryService {

    private final ConcertCategoryRepository concertCategoryRepository;
    private final ConcertCategoryMapper concertCategoryMapper;

    @Transactional(readOnly = true)
    public List<ConcertCategoryResponse> getCategories() {
        return concertCategoryRepository.findAllByOrderByIdAsc().stream()
                .map(concertCategoryMapper::toResponse)
                .toList();
    }
}
