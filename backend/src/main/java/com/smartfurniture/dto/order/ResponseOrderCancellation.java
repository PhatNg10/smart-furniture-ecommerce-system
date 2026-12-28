package com.smartfurniture.dto.order;

import com.smartfurniture.entity.enums.CancelReason;
import com.smartfurniture.entity.enums.CancelledBy;

import java.time.LocalDateTime;

/** Thông tin hủy của một đơn hàng. */
public record ResponseOrderCancellation(
        CancelReason reason,

        // Câu hiện trên màn hình của lý do
        String reasonLabel,

        String note,

        CancelledBy cancelledBy,

        LocalDateTime createdAt
) {
}
