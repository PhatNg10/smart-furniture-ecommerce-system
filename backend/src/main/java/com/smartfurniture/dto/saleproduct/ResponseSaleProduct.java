package com.smartfurniture.dto.saleproduct;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một đợt giảm giá của sản phẩm. */
public record ResponseSaleProduct(
        Integer id,
        Long productId,
        String productName,
        BigDecimal price,
        Integer discountPercent,
        LocalDateTime startAt,
        LocalDateTime endAt
) {
}
