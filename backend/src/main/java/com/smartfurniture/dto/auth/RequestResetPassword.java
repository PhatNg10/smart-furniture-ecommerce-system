package com.smartfurniture.dto.auth;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Mã nhận trong email và mật khẩu mới. */
public record RequestResetPassword(
        @NotNull
        @Pattern(regexp = "[0-9]{6}", message = "Mã gồm 6 chữ số")
        String code,

        @NotNull
        @Pattern(regexp = InputRules.PASSWORD, message = InputRules.PASSWORD_MESSAGE)
        String newPassword
) {
}
