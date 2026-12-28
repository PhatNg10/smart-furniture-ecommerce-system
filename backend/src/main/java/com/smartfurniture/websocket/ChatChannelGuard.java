package com.smartfurniture.websocket;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

/** Chỉ cho người dùng nghe thông báo của chính mình, không cho gửi thẳng qua WebSocket. */
@Component
public class ChatChannelGuard implements ChannelInterceptor {

    private static final String ALLOWED_DESTINATION = "/user/queue/chat";

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        SimpMessageType type = SimpMessageHeaderAccessor.getMessageType(message.getHeaders());
        String destination = SimpMessageHeaderAccessor.getDestination(message.getHeaders());
        boolean isSending = type == SimpMessageType.MESSAGE;
        boolean isWrongSubscription = type == SimpMessageType.SUBSCRIBE && !ALLOWED_DESTINATION.equals(destination);
        if (isSending || isWrongSubscription) {
            throw new MessageDeliveryException(message, "Không được phép");
        }
        return message;
    }
}
