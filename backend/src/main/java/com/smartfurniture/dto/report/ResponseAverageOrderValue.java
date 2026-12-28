package com.smartfurniture.dto.report;

import com.smartfurniture.entity.enums.ApartmentType;

import java.math.BigDecimal;

/** Giá trị đơn trung bình của các đơn có mua gói, theo loại căn hộ. */
public record ResponseAverageOrderValue(
        ApartmentType apartmentType,
        long orderCount,
        BigDecimal averageValue
) {
}
