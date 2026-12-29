package com.smartfurniture.dto.product;

import com.smartfurniture.dto.review.ResponseReviewSummary;
import com.smartfurniture.entity.enums.ProductType;

import java.math.BigDecimal;
import java.util.List;

/** Thông tin đầy đủ của sản phẩm, dùng cho trang chi tiết. */
public record ResponseProductDetail(
        Long id,

        String name,

        String slug,

        ProductType type,

        BigDecimal price,

        // 0 nếu không có đợt giảm giá
        Integer discountPercent,

        // Giá sau khi trừ đợt giảm giá
        BigDecimal salePrice,

        BigDecimal lengthCm,

        BigDecimal widthCm,

        BigDecimal heightCm,

        String material,

        String color,

        String description,

        String modelUrl,

        List<String> imageUrls,

        boolean inStock,
        Integer stockQty,
        boolean requiresDeposit,

        ResponseReviewSummary reviewSummary
) {
}
