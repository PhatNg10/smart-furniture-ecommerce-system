package com.smartfurniture.dto.order;

import java.math.BigDecimal;

/** Một món trong đơn hàng, giá tại lúc đặt. */
public record ResponseOrderItem(
        // Chỉ có một trong hai: sản phẩm hoặc gói căn hộ
        Long productId,

        Integer packageId,

        String name,

        String slug,

        String imageUrl,

        Integer quantity,

        BigDecimal unitPrice,

        Integer discountPercent,

        BigDecimal lineTotal
) {
}
