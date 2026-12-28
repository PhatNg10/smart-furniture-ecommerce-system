package com.smartfurniture.repository;

import com.smartfurniture.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Đọc ghi tin nhắn chat. */
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findBySessionIdOrderById(Long sessionId);
}
