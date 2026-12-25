package com.smartfurniture.dto.customer;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Thông tin khách sửa trong hồ sơ. Trường nào không gửi lên thì giữ giá trị cũ. */
public record RequestUpdateProfile(
        @Pattern(regexp = InputRules.NOT_BLANK, message = InputRules.NOT_BLANK_MESSAGE)
        @Size(max = 100)
        String fullName,

        @Pattern(regexp = InputRules.PHONE, message = InputRules.PHONE_MESSAGE)
        String phone,

        Boolean emailOptIn
) {
}
