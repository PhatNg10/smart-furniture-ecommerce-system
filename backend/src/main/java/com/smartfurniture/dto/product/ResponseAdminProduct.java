package com.smartfurniture.dto.product;

import com.smartfurniture.entity.enums.ProductType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Thông tin sản phẩm cho quản trị viên, có thêm số lượng tồn và trạng thái bán. */
public record ResponseAdminProduct(
        Long id,
        String name,
        String slug,
        ProductType type,
        BigDecimal price,
        BigDecimal lengthCm,
        BigDecimal widthCm,
        BigDecimal heightCm,
        String material,
        String color,
        String description,
        String modelUrl,
        List<String> imageUrls,
        Integer stockQty,
        boolean requiresDeposit,
        boolean active,
        LocalDateTime createdAt
) {
}
