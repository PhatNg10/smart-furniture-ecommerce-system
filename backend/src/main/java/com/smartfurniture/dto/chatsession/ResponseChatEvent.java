package com.smartfurniture.dto.chatsession;

import com.smartfurniture.dto.chatmessage.ResponseChatMessage;

/** Thông báo gửi qua WebSocket đến /user/queue/chat. */
public record ResponseChatEvent(
        ChatEventType type,

        Long sessionId,

        // Chỉ có khi loại là REQUEST
        ResponseChatRequest request,

        // Chỉ có khi loại là ACCEPTED, CLOSED hoặc MISSED
        ResponseChatSession session,

        // Chỉ có khi loại là MESSAGE
        ResponseChatMessage message
) {
}
