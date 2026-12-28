package com.smartfurniture.dto.report;

/** Loại cảnh báo trên trang giám sát an toàn. */
public enum AlertType {
    // Lỗi thanh toán
    PAYMENT_ERROR,
    // Đăng nhập sai nhiều lần
    ABNORMAL_LOGIN,
    // Hủy đơn nhiều lần
    ABNORMAL_CANCEL,

    // Một địa chỉ IP bấm quảng cáo quá nhiều lần (click ảo)
    ABNORMAL_CLICK
}
