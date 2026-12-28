package com.smartfurniture.dto.product;

import com.smartfurniture.entity.enums.ProductType;

import java.math.BigDecimal;

/** Điều kiện tìm và lọc sản phẩm. Trường nào để trống thì không lọc theo trường đó. */
public record RequestSearchProduct(
        // Từ khóa trong tên sản phẩm
        String keyword,

        ProductType type,

        BigDecimal minPrice,

        BigDecimal maxPrice,

        // Kích thước tối đa, để tìm món vừa với chỗ trống trong phòng
        BigDecimal maxLengthCm,

        BigDecimal maxWidthCm,

        BigDecimal maxHeightCm,

        String material,

        String color
) {
}
