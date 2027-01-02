package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.chatmessage.ResponseChatMessage;
import com.smartfurniture.dto.chatsession.RequestSearchChat;
import com.smartfurniture.dto.chatsession.ResponseChatSession;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.service.ChatService;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Quản trị viên xem lại các cuộc chat của nhân viên. */
@RestController
@RequestMapping("/api/admin/chats")
@RequiredArgsConstructor
public class AdminChatController {

    private final ChatService chatService;

    @GetMapping
    ResponsePage<ResponseChatSession> search(@RequestParam(required = false) Long staffId,
                                             @ModelAttribute RequestSearchChat filter,
                                             @RequestParam(defaultValue = "0") @Min(0) int page) {
        return chatService.search(staffId, filter, page);
    }

    @GetMapping("/{sessionId}/messages")
    List<ResponseChatMessage> getMessages(@PathVariable Long sessionId) {
        return chatService.getMessagesForAdmin(sessionId);
    }
}
