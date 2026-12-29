package com.smartfurniture.dto.cart;

import java.math.BigDecimal;

/** Một dòng trong giỏ hàng, giá tính theo thời điểm đang xem. */
public record ResponseCartItem(
        Long id,

        // Chỉ có một trong hai: sản phẩm hoặc gói căn hộ
        Long productId,

        Integer packageId,

        String name,

        String slug,

        String imageUrl,

        BigDecimal unitPrice,

        Integer discountPercent,

        BigDecimal salePrice,

        Integer quantity,

        BigDecimal lineTotal,

        // Số lượng tối đa còn mua được
        int stockQty,

        // Sai khi không đủ hàng hoặc đã ngừng bán
        boolean available
) {
}
