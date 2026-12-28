package com.smartfurniture.dto.campaign;

import com.smartfurniture.dto.common.InputRules;
import com.smartfurniture.entity.enums.CampaignChannel;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Thông tin quản trị viên nhập khi tạo chiến dịch quảng cáo. */
public record RequestCreateCampaign(
        @NotBlank
        @Size(max = 150)
        String name,

        @NotNull
        CampaignChannel channel,

        // Mã gắn trên đường link để biết khách đến từ chiến dịch nào
        @NotNull
        @Pattern(regexp = InputRules.CAMPAIGN_CODE, message = InputRules.CAMPAIGN_CODE_MESSAGE)
        String utmCampaign,

        // Để trống nếu chiến dịch không quảng cáo riêng cho một gói
        Integer packageId,

        @NotNull
        LocalDate startDate,

        @NotNull
        LocalDate endDate,

        @NotNull
        @PositiveOrZero
        @Digits(integer = 12, fraction = 0)
        BigDecimal budget
) {

    @AssertTrue(message = "Ngày kết thúc không được trước ngày bắt đầu")
    public boolean isEndNotBeforeStart() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
