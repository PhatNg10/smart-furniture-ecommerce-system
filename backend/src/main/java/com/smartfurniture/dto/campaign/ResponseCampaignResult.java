package com.smartfurniture.dto.campaign;

import com.smartfurniture.entity.enums.CampaignChannel;

import java.math.BigDecimal;

/** Kết quả của một chiến dịch trong khoảng thời gian đang xem. */
public record ResponseCampaignResult(
        Integer campaignId,
        String campaignName,
        CampaignChannel channel,
        long impressions,
        BigDecimal cost,
        long visitCount,
        long orderCount,
        BigDecimal revenue
) {
}
