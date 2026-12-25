package com.smartfurniture.dto.auth;

import com.smartfurniture.security.UserRole;

/** Thông tin người đang đăng nhập, để giao diện hiển thị đúng tên và quyền. */
public record ResponseCurrentUser(
        Long id,
        String username,
        String fullName,
        UserRole role
) {
}
