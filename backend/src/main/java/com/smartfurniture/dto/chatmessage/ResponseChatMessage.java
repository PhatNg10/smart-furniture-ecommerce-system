package com.smartfurniture.dto.chatmessage;

import com.smartfurniture.entity.enums.ChatSender;

import java.time.LocalDateTime;

/** Một tin nhắn trong phiên chat. */
public record ResponseChatMessage(
        Long id,
        Long sessionId,
        ChatSender sender,
        String content,
        LocalDateTime createdAt
) {
}
