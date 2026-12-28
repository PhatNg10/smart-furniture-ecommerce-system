package com.smartfurniture.security;

import org.springframework.security.core.AuthenticatedPrincipal;

import java.io.Serializable;

/** Người đang đăng nhập, được lưu trong phiên. Controller lấy ra bằng @AuthenticationPrincipal. */
public record CurrentUser(Long id, String username, UserRole role) implements AuthenticatedPrincipal, Serializable {

    /** Tên dùng để tìm các phiên của một tài khoản. Khách và nhân viên có thể trùng id nên phải kèm loại tài khoản. */
    @Override
    public String getName() {
        return role == UserRole.CUSTOMER ? customerName(id) : staffName(id);
    }

    public static String customerName(Long id) {
        return "customer:" + id;
    }

    public static String staffName(Long id) {
        return "staff:" + id;
    }
}
