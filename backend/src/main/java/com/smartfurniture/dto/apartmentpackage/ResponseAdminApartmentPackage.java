package com.smartfurniture.dto.apartmentpackage;

import com.smartfurniture.entity.enums.ApartmentType;

import java.math.BigDecimal;
import java.util.List;

/** Thông tin gói căn hộ cho quản trị viên, có thêm trạng thái bán. */
public record ResponseAdminApartmentPackage(
        Integer id,
        String name,
        String slug,
        ApartmentType apartmentType,
        BigDecimal areaM2,
        BigDecimal packagePrice,
        String description,
        String imageUrl,
        boolean active,
        List<ResponsePackageRoom> rooms
) {
}
