package com.smartfurniture.dto.payment;

import com.smartfurniture.entity.enums.PaymentMethod;
import com.smartfurniture.entity.enums.PaymentStatus;
import com.smartfurniture.entity.enums.PaymentType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một khoản tiền của đơn hàng. */
public record ResponsePayment(
        Long id,
        PaymentType type,
        PaymentMethod method,
        BigDecimal amount,
        PaymentStatus status,
        LocalDateTime paidAt,
        LocalDateTime createdAt
) {
}
