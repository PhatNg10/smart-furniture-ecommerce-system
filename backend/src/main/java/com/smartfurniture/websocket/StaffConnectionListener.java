package com.smartfurniture.websocket;

import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.UserRole;
import com.smartfurniture.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Nhân viên đóng hết các trang đang mở thì tự ngừng trực chat, để khách không bị chuyển đến người vắng mặt. */
@Component
@RequiredArgsConstructor
public class StaffConnectionListener {

    private final ChatService chatService;

    // Mã kết nối và id nhân viên. Một nhân viên có thể mở nhiều trang cùng lúc
    private final Map<String, Long> connections = new ConcurrentHashMap<>();

    @EventListener
    public void onConnect(SessionConnectEvent event) {
        Long staffId = findStaffId(event.getUser());
        if (staffId != null) {
            connections.put(StompHeaderAccessor.wrap(event.getMessage()).getSessionId(), staffId);
        }
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        Long staffId = connections.remove(event.getSessionId());
        if (staffId != null && !connections.containsValue(staffId)) {
            chatService.goOffline(staffId);
        }
    }

    private Long findStaffId(Principal principal) {
        return principal instanceof Authentication authentication
                && authentication.getPrincipal() instanceof CurrentUser user
                && user.role() == UserRole.STAFF ? user.id() : null;
    }
}
