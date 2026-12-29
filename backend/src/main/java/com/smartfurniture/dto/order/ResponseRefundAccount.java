package com.smartfurniture.dto.order;

/** Tài khoản khách muốn nhận tiền hoàn. */
public record ResponseRefundAccount(
        String bank,
        String accountNumber,
        String accountName
) {
}
