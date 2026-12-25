package com.smartfurniture.dto.customer;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Thông tin nhân viên nhập khi tạo tài khoản cho khách tại cửa hàng. */
public record RequestCreateCustomer(
        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotNull
        @Pattern(regexp = InputRules.USERNAME, message = InputRules.USERNAME_MESSAGE)
        String username,

        // Mật khẩu tạm, nhân viên đưa cho khách để khách tự đổi sau
        @NotNull
        @Pattern(regexp = InputRules.PASSWORD, message = InputRules.PASSWORD_MESSAGE)
        String password,

        @NotBlank
        @Size(max = 100)
        String fullName,

        @NotNull
        @Pattern(regexp = InputRules.PHONE, message = InputRules.PHONE_MESSAGE)
        String phone
) {
}
