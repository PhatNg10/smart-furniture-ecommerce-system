package com.smartfurniture.dto.order;

/** Cách thanh toán khách chọn khi đặt hàng. */
public enum CheckoutMethod {
    // Trả toàn bộ ngay bằng mã VietQR
    QR,
    // Trả khi nhận hàng, có thể phải đặt cọc trước
    COD
}
