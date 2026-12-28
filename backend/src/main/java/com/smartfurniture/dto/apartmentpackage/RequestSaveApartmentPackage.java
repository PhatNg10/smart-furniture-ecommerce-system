package com.smartfurniture.dto.apartmentpackage;

import com.smartfurniture.entity.enums.ApartmentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** Thông tin quản trị viên nhập khi thêm hoặc sửa gói căn hộ, gồm cả các phòng trong gói. */
public record RequestSaveApartmentPackage(
        @NotBlank
        @Size(max = 200)
        String name,

        @NotNull
        ApartmentType apartmentType,

        @NotNull
        @Positive
        @Digits(integer = 5, fraction = 1)
        BigDecimal areaM2,

        @NotNull
        @Positive
        @Digits(integer = 12, fraction = 0)
        BigDecimal packagePrice,

        @NotBlank
        @Size(max = 10000)
        String description,

        @NotBlank
        @Size(max = 255)
        String imageUrl,

        @NotEmpty
        List<@NotNull @Valid RequestPackageRoom> rooms
) {
}
