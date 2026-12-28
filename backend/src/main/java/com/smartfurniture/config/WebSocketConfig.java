package com.smartfurniture.config;

import com.smartfurniture.websocket.ChatChannelGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/** Kết nối WebSocket để đẩy thông báo chat ngay lập tức. Người dùng gửi tin nhắn qua API thường. */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final AppProperties properties;
    private final ChatChannelGuard chatChannelGuard;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Chỉ website của cửa hàng được mở kết nối
        registry.addEndpoint("/ws").setAllowedOrigins(properties.frontendUrl());
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue");
        registry.setUserDestinationPrefix("/user");
        // Giữ đúng thứ tự tin nhắn khi gửi đến một người
        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(chatChannelGuard);
    }
}
