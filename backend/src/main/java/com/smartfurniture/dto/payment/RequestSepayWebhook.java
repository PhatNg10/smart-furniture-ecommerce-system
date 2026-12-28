package com.smartfurniture.dto.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Thông báo SePay gửi đến khi tài khoản ngân hàng có giao dịch. Tên trường do SePay quy định. */
public record RequestSepayWebhook(
        // Mã giao dịch của SePay, không đổi khi SePay gửi lại, dùng để tránh ghi nhận hai lần
        @NotNull
        Long id,

        String gateway,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime transactionDate,

        String accountNumber,

        String subAccount,

        String code,

        // Nội dung chuyển khoản, dùng để tìm đơn hàng
        String content,

        // "in" là tiền vào, "out" là tiền ra
        @NotBlank
        String transferType,

        String description,

        @NotNull
        BigDecimal transferAmount,

        BigDecimal accumulated,

        String referenceCode
) {
}
