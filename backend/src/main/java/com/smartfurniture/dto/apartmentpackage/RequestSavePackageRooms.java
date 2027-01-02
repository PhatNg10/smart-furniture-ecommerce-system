package com.smartfurniture.dto.apartmentpackage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Toàn bộ các phòng của một gói, gửi từ trang sắp phòng mẫu. */
public record RequestSavePackageRooms(
        @NotEmpty
        List<@NotNull @Valid RequestPackageRoom> rooms
) {
}
