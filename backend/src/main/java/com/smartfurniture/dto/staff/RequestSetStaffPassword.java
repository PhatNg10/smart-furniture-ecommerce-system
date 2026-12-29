package com.smartfurniture.dto.staff;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Mật khẩu mới quản trị viên đặt cho nhân viên quên mật khẩu. */
public record RequestSetStaffPassword(
        @NotNull
        @Pattern(regexp = InputRules.PASSWORD, message = InputRules.PASSWORD_MESSAGE)
        String password
) {
}
