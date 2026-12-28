package com.smartfurniture.dto.apartmentpackage;

import com.smartfurniture.entity.enums.ApartmentType;

import java.math.BigDecimal;

/** Thông tin ngắn của gói căn hộ, dùng cho trang danh sách. */
public record ResponseApartmentPackageSummary(
        Integer id,

        String name,

        String slug,

        ApartmentType apartmentType,

        BigDecimal areaM2,

        BigDecimal packagePrice,

        // 0 nếu không có đợt giảm giá
        Integer discountPercent,

        // Giá sau khi trừ đợt giảm giá
        BigDecimal salePrice,

        String imageUrl
) {
}
