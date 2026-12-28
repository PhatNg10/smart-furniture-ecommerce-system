package com.smartfurniture.dto.report;

import com.smartfurniture.entity.enums.CampaignChannel;
import com.smartfurniture.entity.enums.ProductType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Bộ lọc của trang báo cáo. */
public record RequestReportFilter(
        @NotNull
        LocalDate fromDate,

        @NotNull
        LocalDate toDate,

        // Để trống nếu xem mọi loại sản phẩm
        ProductType productType,

        // Để trống nếu xem mọi kênh quảng cáo
        CampaignChannel channel
) {

    @AssertTrue(message = "Ngày kết thúc không được trước ngày bắt đầu")
    public boolean isDateRangeValid() {
        return fromDate == null || toDate == null || !toDate.isBefore(fromDate);
    }
}
