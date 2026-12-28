package com.smartfurniture.websocket;

import com.smartfurniture.dto.chatsession.ResponseChatEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Gửi thông báo chat đến một người đang mở website. */
@Component
@RequiredArgsConstructor
public class ChatNotifier {

    private final SimpMessagingTemplate messagingTemplate;

    /** Chỉ gửi sau khi dữ liệu đã lưu xong, để người nhận không thấy tin nhắn chưa có trong CSDL. */
    public void send(String userName, ResponseChatEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            messagingTemplate.convertAndSendToUser(userName, "/queue/chat", event);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                messagingTemplate.convertAndSendToUser(userName, "/queue/chat", event);
            }
        });
    }
}
