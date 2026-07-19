package com.concert.msa.project.domain.payment.mapper;

import com.concert.msa.project.domain.payment.dto.response.PaymentRefundResponse;
import com.concert.msa.project.domain.payment.dto.response.PaymentResponse;
import com.concert.msa.project.domain.payment.entity.Payment;
import com.concert.msa.project.domain.payment.entity.PaymentRefund;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(source = "id", target = "paymentId")
    PaymentResponse toResponse(Payment payment);

    @Mapping(source = "id", target = "refundId")
    @Mapping(source = "payment.id", target = "paymentId")
    PaymentRefundResponse toRefundResponse(PaymentRefund paymentRefund);
}
