package com.smartfurniture.service;

import com.smartfurniture.entity.Voucher;

import java.math.BigDecimal;
import java.util.List;

/** Kết quả tính tiền hàng của một đơn, chưa gồm phí vận chuyển. */
public record OrderQuote(
        List<OrderLine> lines,
        BigDecimal itemsTotal,
        // Tiền cọc nếu khách chọn COD
        BigDecimal depositAmount,
        // Để trống nếu không dùng hoặc không dùng được voucher
        Voucher voucher,
        String voucherError
) {
}
