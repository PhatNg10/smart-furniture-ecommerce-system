package com.smartfurniture.dto.voucher;

import com.smartfurniture.dto.voucherpolicy.ResponseVoucherPolicy;

import java.time.LocalDateTime;

/** Một mã voucher, dùng cho trang quản lý của quản trị viên. */
public record ResponseVoucher(
        Integer id,
        String code,
        ResponseVoucherPolicy policy,
        Integer campaignId,
        String campaignName,
        Integer discountPercent,
        LocalDateTime startAt,
        LocalDateTime endAt,
        Integer usageLimit,
        Integer usedCount,
        boolean active
) {
}
