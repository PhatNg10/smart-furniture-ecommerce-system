package com.smartfurniture.dto.order;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Tài khoản ngân hàng khách nhập để nhận tiền hoàn. */
public record RequestRefundAccount(
        @NotBlank
        @Size(max = 100)
        String bank,

        @NotNull
        @Pattern(regexp = InputRules.BANK_ACCOUNT, message = InputRules.BANK_ACCOUNT_MESSAGE)
        String accountNumber,

        @NotBlank
        @Size(max = 100)
        String accountName
) {
}
