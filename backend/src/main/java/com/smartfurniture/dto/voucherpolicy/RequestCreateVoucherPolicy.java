package com.smartfurniture.dto.voucherpolicy;

import com.smartfurniture.entity.enums.ProductType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Thông tin quản trị viên nhập khi tạo chính sách voucher. */
public record RequestCreateVoucherPolicy(
        @NotBlank
        @Size(max = 100)
        String name,

        @NotNull
        @PositiveOrZero
        @Digits(integer = 12, fraction = 0)
        BigDecimal minOrderValue,

        // Để trống nếu không giới hạn số tiền giảm
        @Positive
        @Digits(integer = 12, fraction = 0)
        BigDecimal maxDiscountAmount,

        // Để trống nếu áp dụng cho mọi loại sản phẩm
        ProductType productType
) {
}
