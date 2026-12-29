package com.smartfurniture.dto.apartmentpackage;

import com.smartfurniture.entity.enums.ApartmentType;

import java.math.BigDecimal;
import java.util.List;

/** Thông tin đầy đủ của gói căn hộ, gồm các phòng và sản phẩm trong gói. */
public record ResponseApartmentPackageDetail(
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

        String description,

        String imageUrl,

        // Đúng khi mọi sản phẩm trong gói đều còn đủ hàng
        boolean inStock,

        // Số gói còn mua được
        int stockQty,

        List<ResponsePackageRoom> rooms
) {
}
