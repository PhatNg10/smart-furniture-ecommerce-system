package com.smartfurniture.entity;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Vị trí của một món đồ trong phòng mẫu, tính bằng mét từ giữa phòng.
 * Món đặt sàn dùng x, z, turn. Món treo tường dùng wall, along, y.
 */
public record RoomPlacement(
        @NotNull
        Long productId,

        Double x,

        Double z,

        // Số lần xoay 90 độ
        @Min(0)
        @Max(3)
        Integer turn,

        // Tường 0 sau, 1 trái, 2 trước, 3 phải
        @Min(0)
        @Max(3)
        Integer wall,

        // Khoảng cách tới giữa bức tường
        Double along,

        // Độ cao của tâm món đồ
        Double y
) {
}
