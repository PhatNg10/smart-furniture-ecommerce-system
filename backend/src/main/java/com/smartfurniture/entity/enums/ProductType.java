package com.smartfurniture.entity.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Loại sản phẩm. */
@Getter
@RequiredArgsConstructor
public enum ProductType {
    SOFA("Sofa"),
    BED("Giường"),
    DINING_TABLE("Bàn ăn"),
    DESK("Bàn làm việc"),
    CHAIR("Ghế"),
    WARDROBE("Tủ quần áo"),
    SHELF("Kệ"),
    MIRROR("Gương"),
    LAMP("Đèn"),
    DECOR("Trang trí");

    // Tên hiện trong email
    private final String label;
}
