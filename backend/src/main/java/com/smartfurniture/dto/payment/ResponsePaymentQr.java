package com.smartfurniture.dto.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Mã VietQR để khách chuyển khoản trả trước. */
public record ResponsePaymentQr(
        String orderCode,

        BigDecimal amount,

        String transferContent,

        String qrImageUrl,

        // Quá thời điểm này mà chưa nhận được tiền thì đơn hết hạn
        LocalDateTime expiresAt
) {
}
