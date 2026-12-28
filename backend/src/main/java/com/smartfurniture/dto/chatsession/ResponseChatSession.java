package com.smartfurniture.dto.chatsession;

import com.smartfurniture.entity.enums.ChatSessionStatus;

import java.time.LocalDateTime;

/** Thông tin một phiên chat. */
public record ResponseChatSession(
        Long id,

        ChatSessionStatus status,

        String customerName,

        // Để trống khi chưa có nhân viên nhận
        String staffName,

        Long productId,

        Integer packageId,

        // Tên sản phẩm hoặc gói khách hỏi, để trống nếu hỏi chung
        String itemName,

        LocalDateTime createdAt,

        LocalDateTime acceptedAt,

        LocalDateTime closedAt
) {
}
