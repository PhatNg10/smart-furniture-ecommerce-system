package com.smartfurniture.dto.report;

import java.time.LocalDate;

/** Kết quả nhận chuyển khoản trong một ngày. */
public record ResponsePaymentResult(
        LocalDate date,

        // Số lần tiền vào đúng và được ghi nhận
        long successCount,

        // Số lần báo lỗi, ví dụ chuyển thiếu tiền hoặc sai chữ ký
        long errorCount
) {
}
