package com.smartfurniture.repository;

import com.smartfurniture.entity.CampaignDailyCost;
import com.smartfurniture.entity.CampaignDailyCostId;
import org.springframework.data.jpa.repository.JpaRepository;

/** Đọc ghi chi phí quảng cáo theo ngày của chiến dịch. */
public interface CampaignDailyCostRepository extends JpaRepository<CampaignDailyCost, CampaignDailyCostId> {
}
