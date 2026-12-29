package com.smartfurniture.dto.order;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Thông tin để tính thử tiền và thời gian giao trước khi đặt hàng. */
public record RequestPreviewOrder(
        @NotNull
        @DecimalMin("-90")
        @DecimalMax("90")
        BigDecimal lat,

        @NotNull
        @DecimalMin("-180")
        @DecimalMax("180")
        BigDecimal lng,

        // Để trống nếu khách chưa chọn ngày, khi đó không có thời gian giao dự kiến
        LocalDate installDate,

        // Để trống nếu không dùng voucher
        String voucherCode
) {
}
