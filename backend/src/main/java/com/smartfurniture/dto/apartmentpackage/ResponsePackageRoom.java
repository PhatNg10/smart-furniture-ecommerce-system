package com.smartfurniture.dto.apartmentpackage;

import com.smartfurniture.entity.RoomPlacement;

import java.util.List;

/** Một phòng trong gói căn hộ, kèm kích thước và các sản phẩm trong phòng. */
public record ResponsePackageRoom(
        Integer id,
        String name,
        Integer lengthCm,
        Integer widthCm,
        Integer heightCm,
        List<ResponseRoomItem> items,
        // Để trống nếu quản trị viên chưa sắp
        List<RoomPlacement> layout
) {
}
