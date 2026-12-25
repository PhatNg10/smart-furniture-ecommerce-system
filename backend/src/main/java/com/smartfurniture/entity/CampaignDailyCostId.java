package com.smartfurniture.entity;

import java.io.Serializable;
import java.time.LocalDate;

/** Khóa chính của CampaignDailyCost, gồm chiến dịch và ngày. */
public record CampaignDailyCostId(Integer campaign, LocalDate statDate) implements Serializable {
}
