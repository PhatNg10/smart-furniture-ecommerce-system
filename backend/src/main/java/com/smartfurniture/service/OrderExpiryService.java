package com.smartfurniture.service;

import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** Tìm các đơn quá hạn chuyển khoản và cho hết hạn. */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderExpiryService {

    private final OrderRepository orderRepository;
    private final OrderProcessService orderProcessService;

    public void expireOverdueOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(OrderService.HOLD_MINUTES);
        for (Long orderId : orderRepository.findIdsByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT, deadline)) {
            try {
                orderProcessService.expire(orderId);
            } catch (RuntimeException exception) {
                // Một đơn lỗi không được làm dừng các đơn còn lại
                log.error("Không cho hết hạn được đơn số {}", orderId, exception);
            }
        }
    }
}
