package com.smartfurniture.dto.chatsession;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Thông tin khách gửi khi mở chat tư vấn. */
public record RequestStartChat(
        // Sản phẩm hoặc gói khách muốn hỏi, để trống cả hai nếu hỏi chung
        Long productId,

        Integer packageId,

        // Câu hỏi, cũng là tin nhắn đầu tiên của phiên chat
        @NotBlank
        @Size(max = 2000)
        String question
) {

    @AssertTrue(message = "Chỉ hỏi về một sản phẩm hoặc một gói căn hộ")
    public boolean isAtMostOneItem() {
        return productId == null || packageId == null;
    }
}
