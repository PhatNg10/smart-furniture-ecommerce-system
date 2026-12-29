package com.smartfurniture.dto.roomplan;

import com.smartfurniture.entity.enums.ProductType;

import java.math.BigDecimal;

/** Sản phẩm để khách kéo vào phòng khi xếp thử, có kích thước và mô hình 3D. */
public record ResponseRoomPlanProduct(
        Long id,
        String name,
        String slug,
        ProductType type,
        BigDecimal salePrice,
        BigDecimal lengthCm,
        BigDecimal widthCm,
        BigDecimal heightCm,
        String modelUrl,
        String imageUrl,
        Integer stockQty
) {
}
