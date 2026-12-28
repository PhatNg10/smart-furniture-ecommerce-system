package com.smartfurniture.dto.report;

import java.time.LocalDateTime;

/** Một cảnh báo trên trang giám sát an toàn. */
public record ResponseSafetyAlert(
        AlertType type,

        // Đối tượng bị cảnh báo: địa chỉ IP, email của khách hoặc nguyên nhân lỗi thanh toán
        String subject,

        long count,

        LocalDateTime firstAt,

        LocalDateTime lastAt
) {
}
