package com.smartfurniture.dto.report;

import java.math.BigDecimal;

/** Vị trí giao của một đơn hàng, dùng để vẽ bản đồ khách hàng. */
public record ResponseCustomerLocation(
        BigDecimal lat,
        BigDecimal lng,
        String provinceName
) {
}
