package com.smartfurniture.dto.order;

import com.smartfurniture.entity.enums.OrderStatus;

import java.time.LocalDate;

/** Điều kiện lọc đơn hàng của nhân viên. Trường nào để trống thì không lọc theo trường đó. */
public record RequestSearchOrder(
        // Mã đơn, họ tên hoặc số điện thoại của khách đặt hoặc người nhận
        String keyword,

        OrderStatus status,

        LocalDate fromDate,

        LocalDate toDate,

        // Đúng thì chỉ lấy đơn còn phải hoàn tiền cho khách
        Boolean needsRefund
) {
}
