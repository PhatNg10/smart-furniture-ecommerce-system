package com.smartfurniture.dto.staff;

import com.smartfurniture.entity.enums.StaffType;

import java.time.LocalDateTime;

/** Thông tin tài khoản nhân viên, trả về cho quản trị viên. */
public record ResponseStaff(
        Long id,
        String email,
        String username,
        String fullName,
        String phone,
        String address,
        StaffType type,
        boolean active,
        LocalDateTime createdAt
) {
}
