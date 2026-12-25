package com.smartfurniture.dto.auth;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Yêu cầu đổi mật khẩu của người đang đăng nhập. */
public record RequestChangePassword(
        @NotBlank
        String currentPassword,

        @NotNull
        @Pattern(regexp = InputRules.PASSWORD, message = InputRules.PASSWORD_MESSAGE)
        String newPassword
) {
}
