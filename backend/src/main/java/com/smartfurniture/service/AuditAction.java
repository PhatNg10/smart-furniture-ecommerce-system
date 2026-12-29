package com.smartfurniture.service;

/** Các thao tác được ghi vào nhật ký. */
public enum AuditAction {
    LOGIN,
    LOGIN_FAILED,
    CHANGE_PASSWORD,
    RESET_PASSWORD,
    CREATE_CUSTOMER,
    CREATE_STAFF,
    UPDATE_STAFF,
    LOCK_ACCOUNT,
    UNLOCK_ACCOUNT,
    CREATE_PRODUCT,
    UPDATE_PRODUCT,
    CHANGE_STOCK,
    CREATE_PACKAGE,
    UPDATE_PACKAGE,
    CREATE_SALE,
    STOP_SALE,
    CREATE_VOUCHER,
    UPDATE_VOUCHER,
    CREATE_CAMPAIGN,
    CREATE_STORE_ORDER,
    UPDATE_ORDER_STATUS,
    CANCEL_ORDER,
    APPROVE_RETURN,
    REJECT_RETURN,
    UPDATE_REFUND_ACCOUNT,
    RECORD_REFUND,
    // Thông báo thanh toán sai chữ ký, sai số tiền, không khớp đơn nào hoặc đến khi đơn đã đóng
    PAYMENT_ERROR
}
