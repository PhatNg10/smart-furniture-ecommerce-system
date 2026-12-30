package com.smartfurniture.dto.report;

import com.smartfurniture.entity.enums.DeviceType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Các lượt truy cập trong một ngày, cùng nguồn và cùng loại thiết bị. */
public record ResponseTrafficResult(
        LocalDate date,

        // Tên kênh quảng cáo, DIRECT nếu khách tự vào, còn lại là tên website dẫn tới
        String source,

        DeviceType deviceType,

        long visitCount,

        // Mỗi trang tính một lần trong một lượt truy cập
        long pageCount,

        // Số lượt có xem sản phẩm hoặc gói, rồi thêm vào giỏ, đặt hàng, mua
        long viewedCount,

        long cartCount,

        long checkoutCount,

        long purchaseCount,

        long orderCount,

        // Tiền hàng của các đơn đã hoàn tất, không gồm phí vận chuyển
        BigDecimal revenue
) {
}
