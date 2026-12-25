package com.smartfurniture.dto.customer;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Thông tin khách nhập khi tự đăng ký tài khoản. */
public record RequestRegister(
        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotNull
        @Pattern(regexp = InputRules.USERNAME, message = InputRules.USERNAME_MESSAGE)
        String username,

        @NotNull
        @Pattern(regexp = InputRules.PASSWORD, message = InputRules.PASSWORD_MESSAGE)
        String password,

        // Khách đồng ý nhận email khuyến mãi. Không gửi lên nghĩa là không đồng ý
        Boolean emailOptIn
) {
}
