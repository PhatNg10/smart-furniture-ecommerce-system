package com.smartfurniture.dto.order;

/** Một sản phẩm trong gói đã mua, số lượng tính cho một gói. */
public record ResponsePackageItem(
        String name,
        String slug,
        int quantity
) {
}
