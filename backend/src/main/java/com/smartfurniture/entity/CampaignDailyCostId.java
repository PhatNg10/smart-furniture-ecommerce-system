package com.smartfurniture.entity;

import java.io.Serializable;
import java.time.LocalDate;

// Khóa ghép của CampaignDailyCost
public record CampaignDailyCostId(Integer campaign, LocalDate statDate) implements Serializable {
}
