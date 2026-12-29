package com.smartfurniture.dto.order;

import com.smartfurniture.entity.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Thông tin ngắn của đơn hàng, dùng cho trang danh sách. */
public record ResponseOrderSummary(
        Long id,
        String orderCode,
        String customerName,
        OrderStatus status,
        List<ResponseOrderItem> items,
        BigDecimal totalAmount,

        // Số tiền còn phải hoàn cho khách, 0 nếu không phải hoàn
        BigDecimal refundDue,

        LocalDate installDate,
        LocalDateTime createdAt,

        // Để trống nếu đơn chưa hoàn tất
        LocalDateTime completedAt
) {
}
