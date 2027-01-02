package com.smartfurniture.repository;

import com.smartfurniture.entity.ChatMessage;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Đọc ghi tin nhắn chat. */
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findBySessionIdOrderById(Long sessionId);

    // Các tin gần nhất trong mọi cuộc chat của khách, tin mới đứng trước
    @Query("select m from ChatMessage m where m.session.customer.id = :customerId order by m.createdAt desc, m.id desc")
    List<ChatMessage> findLatestByCustomer(Long customerId, Limit limit);
}
