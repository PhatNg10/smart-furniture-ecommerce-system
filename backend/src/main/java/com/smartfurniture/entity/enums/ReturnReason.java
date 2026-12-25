package com.smartfurniture.entity.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Lý do khách yêu cầu hoàn trả hàng. */
@Getter
@RequiredArgsConstructor
public enum ReturnReason {
    DAMAGED("Hàng hỏng, trầy xước khi nhận"),
    DEFECTIVE("Hàng bị lỗi khi sử dụng"),
    WRONG_ITEM("Giao sai sản phẩm"),
    MISSING_PARTS("Thiếu sản phẩm hoặc phụ kiện"),
    NOT_AS_DESCRIBED("Hàng khác với mô tả trên website"),
    OTHER("Lý do khác");

    // Câu hiện cho người dùng chọn trong form
    private final String label;
}
