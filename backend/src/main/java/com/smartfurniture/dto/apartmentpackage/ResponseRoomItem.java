package com.smartfurniture.dto.apartmentpackage;

import java.math.BigDecimal;

/** Một sản phẩm trong phòng của gói, kèm số lượng. */
public record ResponseRoomItem(
        Long productId,
        String productName,
        String productSlug,
        String imageUrl,
        Integer quantity,
        // Giá bán lẻ của một sản phẩm, chưa trừ giảm giá
        BigDecimal price
) {
}
