package com.smartfurniture.dto.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Mã VietQR để khách chuyển khoản trả trước. */
public record ResponsePaymentQr(
        String orderCode,

        // Khoản phải trả của đơn
        BigDecimal amount,

        // Số tiền trong mã QR, khác khoản phải trả khi chạy demo
        BigDecimal transferAmount,

        String transferContent,

        String qrImageUrl,

        // Quá thời điểm này mà chưa nhận được tiền thì đơn hết hạn
        LocalDateTime expiresAt
) {
}
