package com.smartfurniture.dto.order;

import com.smartfurniture.entity.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Kết quả kiểm tra hóa đơn khi quét mã QR: thông tin gốc và trạng thái của đơn. */
public record ResponseInvoiceCheck(
        String orderCode,
        LocalDateTime createdAt,
        OrderStatus status,
        List<ResponseOrderItem> items,

        // Tiền hàng đã trừ giảm giá, chưa trừ voucher
        BigDecimal itemsTotal,

        BigDecimal voucherDiscount,
        BigDecimal shippingFee,
        BigDecimal totalAmount
) {
}
