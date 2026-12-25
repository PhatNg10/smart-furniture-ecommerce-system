package com.smartfurniture.dto.staff;

import com.smartfurniture.dto.common.InputRules;
import com.smartfurniture.entity.enums.StaffType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Thông tin quản trị viên nhập khi tạo tài khoản nhân viên. */
public record RequestCreateStaff(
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

        @NotBlank
        @Size(max = 100)
        String fullName,

        @NotNull
        @Pattern(regexp = InputRules.PHONE, message = InputRules.PHONE_MESSAGE)
        String phone,

        @NotBlank
        @Size(max = 255)
        String address,

        @NotNull
        StaffType type
) {
}
