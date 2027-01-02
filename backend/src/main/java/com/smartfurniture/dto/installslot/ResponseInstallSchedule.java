package com.smartfurniture.dto.installslot;

import com.smartfurniture.entity.enums.OrderStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Lịch của một đội trong một ngày. */
public record ResponseInstallSchedule(
        LocalDate workDate,

        Integer teamId,

        String teamName,

        // Các trường dưới đây để trống nếu đội còn rảnh ngày đó
        Long orderId,

        String orderCode,

        OrderStatus orderStatus,

        String receiverName,

        String receiverPhone,

        String address,

        // Phường, xã và tỉnh, để lọc lịch theo khu vực
        String areaName,

        // Lời dặn của khách khi giao
        String note,

        LocalDateTime estimatedArrivalAt
) {
}
