package com.smartfurniture.dto.order;

import com.smartfurniture.entity.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Thông tin ngắn của đơn hàng, dùng cho trang danh sách. */
public record ResponseOrderSummary(
        Long id,
        String orderCode,
        String customerName,
        OrderStatus status,
        BigDecimal totalAmount,
        LocalDate installDate,
        LocalDateTime createdAt
) {
}
