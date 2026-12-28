package com.smartfurniture.dto.apartmentpackage;

/** Một sản phẩm trong phòng của gói, kèm số lượng. */
public record ResponseRoomItem(
        Long productId,
        String productName,
        String productSlug,
        String imageUrl,
        Integer quantity
) {
}
