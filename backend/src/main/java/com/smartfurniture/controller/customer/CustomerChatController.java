package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.chatmessage.RequestSendMessage;
import com.smartfurniture.dto.chatmessage.ResponseChatMessage;
import com.smartfurniture.dto.chatsession.RequestStartChat;
import com.smartfurniture.dto.chatsession.ResponseChatSession;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Khách chat với nhân viên tư vấn. */
@RestController
@RequestMapping("/api/customer/chat")
@RequiredArgsConstructor
public class CustomerChatController {

    private final ChatService chatService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseChatSession start(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody RequestStartChat form) {
        return chatService.start(user.id(), form);
    }

    // Trả về 204 nếu khách không có cuộc chat nào đang mở
    @GetMapping("/current")
    ResponseEntity<ResponseChatSession> getCurrent(@AuthenticationPrincipal CurrentUser user) {
        return chatService.getCurrent(user.id()).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    // Nội dung các cuộc chat trước đây, kể cả cuộc đang mở
    @GetMapping("/messages")
    List<ResponseChatMessage> getHistory(@AuthenticationPrincipal CurrentUser user) {
        return chatService.getHistory(user.id());
    }

    @GetMapping("/{sessionId}/messages")
    List<ResponseChatMessage> getMessages(@AuthenticationPrincipal CurrentUser user, @PathVariable Long sessionId) {
        return chatService.getMessages(sessionId, user);
    }

    @PostMapping("/{sessionId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseChatMessage sendMessage(@AuthenticationPrincipal CurrentUser user, @PathVariable Long sessionId,
                                    @Valid @RequestBody RequestSendMessage form) {
        return chatService.sendMessage(sessionId, user, form.content());
    }

    @PostMapping("/{sessionId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void close(@AuthenticationPrincipal CurrentUser user, @PathVariable Long sessionId) {
        chatService.close(sessionId, user);
    }
}
