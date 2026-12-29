package com.smartfurniture.dto.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Kết quả tính thử của đơn hàng, chưa tạo đơn. */
public record ResponseOrderPreview(
        List<ResponseOrderItem> items,

        // Tiền hàng đã trừ giảm giá, chưa trừ voucher
        BigDecimal itemsTotal,

        BigDecimal voucherDiscount,
        BigDecimal shippingFee,

        BigDecimal totalAmount,

        // Tiền cọc nếu chọn COD, 0 nếu không phải đặt cọc
        BigDecimal depositAmount,

        // Để trống nếu chưa chọn ngày lắp
        LocalDateTime estimatedArrivalAt,

        // Lý do voucher không dùng được, để trống nếu voucher hợp lệ hoặc không nhập
        String voucherError
) {
}
