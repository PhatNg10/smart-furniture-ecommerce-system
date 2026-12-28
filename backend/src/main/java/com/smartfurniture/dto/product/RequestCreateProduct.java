package com.smartfurniture.dto.product;

import com.smartfurniture.entity.enums.ProductType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** Thông tin quản trị viên nhập khi thêm sản phẩm. */
public record RequestCreateProduct(
        @NotBlank
        @Size(max = 200)
        String name,

        @NotNull
        ProductType type,

        @NotNull
        @Positive
        @Digits(integer = 12, fraction = 0)
        BigDecimal price,

        @NotNull
        @Positive
        @Digits(integer = 5, fraction = 1)
        BigDecimal lengthCm,

        @NotNull
        @Positive
        @Digits(integer = 5, fraction = 1)
        BigDecimal widthCm,

        @NotNull
        @Positive
        @Digits(integer = 5, fraction = 1)
        BigDecimal heightCm,

        @NotBlank
        @Size(max = 100)
        String material,

        @NotBlank
        @Size(max = 50)
        String color,

        @NotBlank
        @Size(max = 10000)
        String description,

        // Đường dẫn mô hình 3D, để trống nếu chưa có
        @Size(max = 255)
        String modelUrl,

        @NotNull
        @PositiveOrZero
        Integer stockQty,

        @NotNull
        Boolean requiresDeposit,

        // Ảnh đứng đầu là ảnh đại diện
        @NotEmpty
        List<@NotBlank @Size(max = 255) String> imageUrls
) {
}
