package com.smartfurniture.dto.common;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Một món khách chọn: một sản phẩm hoặc một gói căn hộ, kèm số lượng. */
public record RequestItem(
        Long productId,

        Integer packageId,

        @NotNull
        @Min(1)
        @Max(999)
        Integer quantity
) {

    @AssertTrue(message = "Chọn một sản phẩm hoặc một gói căn hộ")
    public boolean isOneItemChosen() {
        return (productId == null) != (packageId == null);
    }
}
