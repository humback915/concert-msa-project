package com.concert.msa.project.domain.order.repository;

import com.concert.msa.project.domain.order.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderRepositoryCustom {

    Page<Order> findRecentOrdersByUserId(Long userId, Pageable pageable);
}
