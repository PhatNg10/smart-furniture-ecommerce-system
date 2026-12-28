package com.smartfurniture.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Doanh thu và số đơn hoàn tất trong một ngày. Doanh thu không gồm phí vận chuyển. */
public record ResponseRevenueByDate(
        LocalDate date,
        long orderCount,
        BigDecimal revenue
) {
}
