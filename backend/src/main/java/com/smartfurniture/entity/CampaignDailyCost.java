package com.smartfurniture.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Chi phí và số lượt hiển thị quảng cáo của một chiến dịch trong một ngày, dùng cho báo cáo. */
@Entity
@Table(name = "campaign_daily_cost")
@IdClass(CampaignDailyCostId.class)
@Getter
@Setter
@NoArgsConstructor
public class CampaignDailyCost {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private Campaign campaign;

    @Id
    private LocalDate statDate;

    @Column(nullable = false)
    private Integer impressions;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal cost;
}
