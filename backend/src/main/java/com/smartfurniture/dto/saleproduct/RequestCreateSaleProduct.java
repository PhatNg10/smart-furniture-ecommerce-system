package com.smartfurniture.dto.saleproduct;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** Thông tin quản trị viên nhập khi tạo đợt giảm giá cho một sản phẩm. */
public record RequestCreateSaleProduct(
        @NotNull
        Long productId,

        @NotNull
        @Min(1)
        @Max(95)
        Integer discountPercent,

        @NotNull
        LocalDateTime startAt,

        @NotNull
        @Future
        LocalDateTime endAt
) {

    @AssertTrue(message = "Thời điểm kết thúc phải sau thời điểm bắt đầu")
    public boolean isEndAfterStart() {
        return startAt == null || endAt == null || endAt.isAfter(startAt);
    }
}
