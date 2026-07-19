package com.concert.msa.project.domain.order.repository;

import com.querydsl.jpa.impl.JPAQueryFactory;
import com.concert.msa.project.domain.order.entity.Order;
import com.concert.msa.project.domain.order.entity.QOrder;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    @Override
    public Page<Order> findRecentOrdersByUserId(Long userId, Pageable pageable) {
        QOrder order = QOrder.order;
        LocalDateTime oneYearAgo = LocalDateTime.now().minusYears(1);

        Long total = queryFactory
                .select(order.count())
                .from(order)
                .where(
                        order.userId.eq(userId),
                        order.createdDate.after(oneYearAgo)
                )
                .fetchOne();

        long totalCount = total != null ? total : 0L;

        if (totalCount == 0) {
            return new PageImpl<>(Collections.emptyList(), pageable, 0L);
        }

        List<Order> content = queryFactory
                .selectFrom(order)
                .where(
                        order.userId.eq(userId),
                        order.createdDate.after(oneYearAgo)
                )
                .orderBy(order.createdDate.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        return new PageImpl<>(content, pageable, totalCount);
    }
}
