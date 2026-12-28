package com.smartfurniture.dto.apartmentpackage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Một phòng trong gói căn hộ đang được thêm hoặc sửa. */
public record RequestPackageRoom(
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

        @NotEmpty
        List<@NotNull @Valid RequestRoomItem> items
) {
}
