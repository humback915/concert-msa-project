package com.concert.msa.project.domain.concertcategory.service;

import com.concert.msa.project.domain.concert.entity.ConcertCategory;
import com.concert.msa.project.domain.concert.repository.ConcertRepository;
import com.concert.msa.project.domain.concertcategory.dto.request.ConcertCategoryCreateRequest;
import com.concert.msa.project.domain.concertcategory.dto.request.ConcertCategoryUpdateRequest;
import com.concert.msa.project.domain.concertcategory.dto.response.ConcertCategoryResponse;
import com.concert.msa.project.domain.concertcategory.mapper.ConcertCategoryMapper;
import com.concert.msa.project.domain.concertcategory.repository.ConcertCategoryRepository;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConcertCategoryAdminService {

    private final ConcertCategoryRepository concertCategoryRepository;
    private final ConcertRepository concertRepository;
    private final ConcertCategoryMapper concertCategoryMapper;

    @Transactional
    public ConcertCategoryResponse createCategory(ConcertCategoryCreateRequest request) {
        ConcertCategory parent = null;
        if (request.getParentId() != null) {
            parent = concertCategoryRepository.findById(request.getParentId())
                    .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CATEGORY));
        }

        ConcertCategory category = ConcertCategory.builder()
                .name(request.getName())
                .parent(parent)
                .build();

        return concertCategoryMapper.toResponse(concertCategoryRepository.save(category));
    }

    @Transactional
    public ConcertCategoryResponse updateCategory(Long categoryId, ConcertCategoryUpdateRequest request) {
        ConcertCategory category = findCategory(categoryId);
        category.setName(request.getName());
        return concertCategoryMapper.toResponse(category);
    }

    @Transactional
    public void deleteCategory(Long categoryId) {
        ConcertCategory category = findCategory(categoryId);

        if (concertCategoryRepository.existsByParentId(categoryId)) {
            throw new DomainException(DomainExceptionCode.CATEGORY_HAS_CHILDREN);
        }

        if (concertRepository.existsByCategoryId(categoryId)) {
            throw new DomainException(DomainExceptionCode.CATEGORY_HAS_CONCERTS);
        }

        concertCategoryRepository.delete(category);
    }

    private ConcertCategory findCategory(Long categoryId) {
        return concertCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CATEGORY));
    }
}
