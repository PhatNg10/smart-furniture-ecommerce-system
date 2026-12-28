package com.smartfurniture.dto.report;

/** Số lượt hỏi tư vấn của một sản phẩm hoặc gói căn hộ. */
public record ResponseConsultedItem(
        // Chỉ có một trong hai: sản phẩm hoặc gói căn hộ
        Long productId,

        Integer packageId,

        String name,

        long chatCount
) {
}
