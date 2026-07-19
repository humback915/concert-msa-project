package com.concert.msa.project.domain.payment.repository;

import com.concert.msa.project.domain.payment.entity.PaymentRefund;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRefundRepository extends JpaRepository<PaymentRefund, Long> {

    List<PaymentRefund> findAllByPaymentId(Long paymentId);
}
