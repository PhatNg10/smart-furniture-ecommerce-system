package com.smartfurniture.dto.voucherpolicy;

import com.smartfurniture.entity.enums.ProductType;

import java.math.BigDecimal;

/** Một chính sách voucher. */
public record ResponseVoucherPolicy(
        Integer id,
        String name,
        Integer discountPercent,
        BigDecimal minOrderValue,
        BigDecimal maxDiscountAmount,
        ProductType productType
) {
}
