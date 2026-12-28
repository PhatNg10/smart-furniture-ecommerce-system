package com.smartfurniture.dto.salepackage;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một đợt giảm giá của gói căn hộ. */
public record ResponseSalePackage(
        Integer id,
        Integer packageId,
        String packageName,
        BigDecimal packagePrice,
        Integer discountPercent,
        LocalDateTime startAt,
        LocalDateTime endAt
) {
}
