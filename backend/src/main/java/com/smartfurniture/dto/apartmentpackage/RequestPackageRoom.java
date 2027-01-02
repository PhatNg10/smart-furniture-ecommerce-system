package com.smartfurniture.dto.apartmentpackage;

import com.smartfurniture.entity.RoomPlacement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Một phòng của gói căn hộ đang được thêm hoặc sửa. */
public record RequestPackageRoom(
        // Mã phòng đang có. Phòng mới thì để trống
        Integer id,

        @NotBlank
        @Size(max = 50)
        String name,

        @NotNull
        @Positive
        Integer lengthCm,

        @NotNull
        @Positive
        Integer widthCm,

        @NotNull
        @Positive
        Integer heightCm,

        // Mỗi món đồ một dòng, số lượng của sản phẩm là số dòng có cùng mã
        @NotEmpty
        List<@NotNull @Valid RoomPlacement> layout
) {
}
