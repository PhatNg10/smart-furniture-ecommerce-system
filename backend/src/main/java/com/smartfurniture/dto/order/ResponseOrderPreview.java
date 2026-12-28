package com.smartfurniture.dto.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Kết quả tính thử của đơn hàng, chưa tạo đơn. */
public record ResponseOrderPreview(
        List<ResponseOrderItem> items,

        BigDecimal itemsTotal,

        BigDecimal shippingFee,

        BigDecimal totalAmount,

        // Tiền cọc nếu chọn COD, 0 nếu không phải đặt cọc
        BigDecimal depositAmount,

        LocalDateTime estimatedArrivalAt,

        // Lý do voucher không dùng được, để trống nếu voucher hợp lệ hoặc không nhập
        String voucherError
) {
}
