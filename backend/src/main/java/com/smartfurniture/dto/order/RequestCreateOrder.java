package com.smartfurniture.dto.order;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Thông tin khách nhập khi đặt hàng. Các món được lấy từ giỏ hàng. */
public record RequestCreateOrder(
        // Họ tên và số điện thoại của khách, chỉ cần khi tài khoản chưa có
        @Pattern(regexp = InputRules.NOT_BLANK, message = InputRules.NOT_BLANK_MESSAGE)
        @Size(max = 100)
        String customerName,

        @Pattern(regexp = InputRules.PHONE, message = InputRules.PHONE_MESSAGE)
        String customerPhone,

        // Người nhận hàng, để trống nếu chính khách nhận
        @Pattern(regexp = InputRules.NOT_BLANK, message = InputRules.NOT_BLANK_MESSAGE)
        @Size(max = 100)
        String receiverName,

        @Pattern(regexp = InputRules.PHONE, message = InputRules.PHONE_MESSAGE)
        String receiverPhone,

        @NotBlank
        @Size(max = 255)
        String addressText,

        // Lời dặn khi giao hàng, để trống nếu không có
        @Size(max = 255)
        String note,

        @NotBlank
        String wardCode,

        @NotNull
        @DecimalMin("-90")
        @DecimalMax("90")
        BigDecimal lat,

        @NotNull
        @DecimalMin("-180")
        @DecimalMax("180")
        BigDecimal lng,

        @NotNull
        LocalDate installDate,

        // Để trống nếu không dùng voucher
        String voucherCode,

        @NotNull
        CheckoutMethod checkoutMethod
) {

    @AssertTrue(message = "Nhập cả họ tên và số điện thoại người nhận, hoặc bỏ qua cả hai")
    public boolean isReceiverComplete() {
        return (receiverName == null) == (receiverPhone == null);
    }
}
