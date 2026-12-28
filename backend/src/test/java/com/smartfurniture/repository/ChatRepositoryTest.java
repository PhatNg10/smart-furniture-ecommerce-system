package com.smartfurniture.repository;

import com.smartfurniture.entity.ChatMessage;
import com.smartfurniture.entity.ChatSession;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.enums.ChatSender;
import com.smartfurniture.entity.enums.ChatSessionStatus;
import com.smartfurniture.entity.enums.StaffType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test phiên chat và tin nhắn. */
class ChatRepositoryTest extends RepositoryTest {

    @Autowired
    ChatSessionRepository chatSessionRepository;

    @Autowired
    ChatMessageRepository chatMessageRepository;

    @Test
    @DisplayName("Tìm phiên đang mở của khách, của nhân viên và phiên chờ quá lâu")
    void findSession() {
        Customer an = customer("an");
        Customer binh = customer("binh");
        Staff staff = staff("nv1", StaffType.STAFF, NOW);
        chat(an, staff, null, ChatSessionStatus.ACTIVE);
        chat(binh, null, null, ChatSessionStatus.WAITING);
        chat(customer("chi"), null, null, ChatSessionStatus.CLOSED);

        var open = List.of(ChatSessionStatus.WAITING, ChatSessionStatus.ACTIVE);
        assertTrue(chatSessionRepository.findFirstByCustomerIdAndStatusInOrderByIdDesc(binh.getId(), open).isPresent());
        assertTrue(chatSessionRepository.findFirstByStaffIdAndStatus(staff.getId(), ChatSessionStatus.ACTIVE).isPresent());
        assertEquals(1, chatSessionRepository.findByStatusOrderById(ChatSessionStatus.WAITING).size());
    }

    @Test
    @DisplayName("Tin nhắn được đọc theo đúng thứ tự gửi")
    void messagesInOrder() {
        ChatSession session = chat(customer("an"), null, null, ChatSessionStatus.WAITING);
        for (String content : List.of("Ghế này còn màu xám không?", "Còn bạn nhé")) {
            ChatMessage message = new ChatMessage();
            message.setSession(session);
            message.setSender(ChatSender.CUSTOMER);
            message.setContent(content);
            em.persist(message);
        }
        saveAndClear();

        List<ChatMessage> messages = chatMessageRepository.findBySessionIdOrderById(session.getId());
        assertEquals(2, messages.size());
        assertEquals("Ghế này còn màu xám không?", messages.getFirst().getContent());
    }
}
