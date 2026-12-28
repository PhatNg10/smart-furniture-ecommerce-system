package com.smartfurniture.dto.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Yêu cầu đổi số lượng của một dòng trong giỏ hàng. */
public record RequestUpdateCartItem(
        @NotNull
        @Min(1)
        @Max(999)
        Integer quantity
) {
}
