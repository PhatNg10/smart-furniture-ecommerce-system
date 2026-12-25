package com.smartfurniture.dto.customer;

import java.time.LocalDateTime;

/** Thông tin tài khoản khách, trả về cho nhân viên và quản trị viên. */
public record ResponseCustomer(
        Long id,
        String email,
        String username,
        String fullName,
        String phone,
        boolean active,
        LocalDateTime createdAt
) {
}
