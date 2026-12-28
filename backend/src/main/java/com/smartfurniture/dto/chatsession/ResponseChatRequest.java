package com.smartfurniture.dto.chatsession;

import java.time.LocalDateTime;

/** Yêu cầu chat gửi đến nhân viên đứng đầu hàng đợi. */
public record ResponseChatRequest(
        Long sessionId,

        String customerName,

        String question,

        Long productId,

        Integer packageId,

        // Tên sản phẩm hoặc gói khách hỏi, để trống nếu hỏi chung
        String itemName,

        // Quá thời điểm này thì yêu cầu chuyển cho nhân viên khác
        LocalDateTime expiresAt
) {
}
