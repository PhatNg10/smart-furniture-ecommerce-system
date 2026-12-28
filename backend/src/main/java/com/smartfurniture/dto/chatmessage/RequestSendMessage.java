package com.smartfurniture.dto.chatmessage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Tin nhắn khách hoặc nhân viên gửi trong phiên chat. */
public record RequestSendMessage(
        @NotBlank
        @Size(max = 2000)
        String content
) {
}
