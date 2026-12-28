package com.smartfurniture.dto.campaign;

import com.smartfurniture.entity.enums.CampaignChannel;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Một chiến dịch quảng cáo. */
public record ResponseCampaign(
        Integer id,

        String name,

        CampaignChannel channel,

        String utmCampaign,

        // Đường link để đặt trong quảng cáo
        String trackingUrl,

        Integer packageId,

        String packageName,

        LocalDate startDate,

        LocalDate endDate,

        BigDecimal budget
) {
}
