package com.smartfurniture.dto.auth;

import jakarta.validation.constraints.NotBlank;

/** Thông tin đăng nhập của khách hoặc nhân viên. */
public record RequestLogin(
        // Email hoặc tên đăng nhập
        @NotBlank
        String login,

        @NotBlank
        String password
) {
}
