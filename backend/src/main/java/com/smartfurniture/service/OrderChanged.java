package com.smartfurniture.service;

import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.enums.OrderStatus;

/** Báo đơn hàng vừa sang trạng thái mới, để gửi email cho khách sau khi lưu xong. */
public record OrderChanged(Long orderId, Long customerId, String email, OrderStatus status) {

    static OrderChanged of(Order order) {
        Customer customer = order.getCustomer();
        return new OrderChanged(order.getId(), customer.getId(), customer.getEmail(), order.getStatus());
    }
}
