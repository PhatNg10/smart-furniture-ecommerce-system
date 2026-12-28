package com.smartfurniture.dto.apartmentpackage;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Một sản phẩm đặt trong phòng của gói, kèm số lượng. */
public record RequestRoomItem(
        @NotNull
        Long productId,

        @NotNull
        @Min(1)
        Integer quantity
) {
}
