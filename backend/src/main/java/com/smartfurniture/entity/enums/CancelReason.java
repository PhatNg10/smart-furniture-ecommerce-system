package com.smartfurniture.entity.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Lý do hủy đơn hàng. */
@Getter
@RequiredArgsConstructor
public enum CancelReason {
    CHANGED_MIND("Đổi ý, không muốn mua nữa"),
    WRONG_ORDER("Đặt nhầm sản phẩm hoặc địa chỉ"),
    BETTER_PRICE("Tìm được nơi khác giá tốt hơn"),
    DELIVERY_TIME("Ngày giao không phù hợp"),
    UNREACHABLE("Không liên lạc được với khách"),
    OTHER("Lý do khác");

    // Câu hiện cho người dùng chọn trong form
    private final String label;
}
