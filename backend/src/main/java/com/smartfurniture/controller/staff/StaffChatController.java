package com.smartfurniture.controller.staff;

import com.smartfurniture.dto.chatmessage.RequestSendMessage;
import com.smartfurniture.dto.chatmessage.ResponseChatMessage;
import com.smartfurniture.dto.chatsession.RequestSearchChat;
import com.smartfurniture.dto.chatsession.ResponseChatSession;
import com.smartfurniture.dto.chatsession.ResponseStaffChatState;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.ChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Nhân viên trực chat và tư vấn cho khách. */
@RestController
@RequestMapping("/api/staff/chat")
@RequiredArgsConstructor
public class StaffChatController {

    private final ChatService chatService;

    @GetMapping
    ResponseStaffChatState getState(@AuthenticationPrincipal CurrentUser staff) {
        return chatService.getState(staff.id());
    }

    // Các cuộc chat nhân viên này đã tiếp
    @GetMapping("/history")
    ResponsePage<ResponseChatSession> getHistory(@AuthenticationPrincipal CurrentUser staff,
                                                 @ModelAttribute RequestSearchChat filter,
                                                 @RequestParam(defaultValue = "0") @Min(0) int page) {
        return chatService.search(staff.id(), filter, page);
    }

    @PostMapping("/online")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void goOnline(@AuthenticationPrincipal CurrentUser staff) {
        chatService.goOnline(staff.id());
    }

    @PostMapping("/offline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void goOffline(@AuthenticationPrincipal CurrentUser staff) {
        chatService.goOffline(staff.id());
    }

    @PostMapping("/{sessionId}/accept")
    ResponseChatSession accept(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long sessionId) {
        return chatService.accept(sessionId, staff.id());
    }

    @PostMapping("/{sessionId}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void decline(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long sessionId) {
        chatService.decline(sessionId, staff.id());
    }

    @GetMapping("/{sessionId}/messages")
    List<ResponseChatMessage> getMessages(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long sessionId) {
        return chatService.getMessages(sessionId, staff);
    }

    @PostMapping("/{sessionId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseChatMessage sendMessage(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long sessionId,
                                    @Valid @RequestBody RequestSendMessage form) {
        return chatService.sendMessage(sessionId, staff, form.content());
    }

    @PostMapping("/{sessionId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void close(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long sessionId) {
        chatService.close(sessionId, staff);
    }
}
