package com.smartfurniture.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Email của tài khoản khách cần đặt lại mật khẩu. */
public record RequestForgotPassword(
        @NotBlank
        @Email
        @Size(max = 255)
        String email
) {
}
