package com.smartfurniture.dto.product;

import com.smartfurniture.entity.enums.ProductType;

import java.math.BigDecimal;

/** Thông tin ngắn của sản phẩm, dùng cho trang danh sách và danh sách yêu thích. */
public record ResponseProductSummary(
        Long id,

        String name,

        String slug,

        ProductType type,

        BigDecimal price,

        // 0 nếu không có đợt giảm giá
        Integer discountPercent,

        // Giá sau khi trừ đợt giảm giá
        BigDecimal salePrice,

        String imageUrl,

        boolean inStock,
        Integer stockQty
) {
}
