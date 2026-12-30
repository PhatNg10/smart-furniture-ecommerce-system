package com.smartfurniture.repository;

import com.smartfurniture.dto.campaign.ResponseCampaignResult;
import com.smartfurniture.entity.Campaign;
import com.smartfurniture.entity.enums.CampaignChannel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import com.smartfurniture.entity.enums.ProductType;

/** Đọc ghi chiến dịch quảng cáo. */
public interface CampaignRepository extends JpaRepository<Campaign, Integer> {

    boolean existsByUtmCampaign(String utmCampaign);

    // Kết quả từng chiến dịch: chi phí, lượt truy cập, số đơn hoàn tất và doanh thu.
    // Loại sản phẩm chỉ lọc số đơn và doanh thu. Không lấy ngày toDate
    @Query("""
            select new com.smartfurniture.dto.campaign.ResponseCampaignResult(
                c.id, c.name, c.channel,
                (select coalesce(sum(d.impressions), 0) from CampaignDailyCost d
                    where d.campaign = c and d.statDate >= :fromDate and d.statDate < :toDate),
                (select coalesce(sum(d.cost), 0) from CampaignDailyCost d
                    where d.campaign = c and d.statDate >= :fromDate and d.statDate < :toDate),
                (select count(distinct e.sessionId) from EventLog e
                    where e.utmCampaign = c.utmCampaign
                      and e.createdAt >= :fromTime and e.createdAt < :toTime),
                (select count(o) from Order o
                    where o.status = COMPLETED
                      and o.completedAt >= :fromTime and o.completedAt < :toTime
                      and (:productType is null or exists (
                            select 1 from OrderItem x where x.order = o and x.product.type = :productType
                                  and x.apartmentPackage is null))
                      and exists (select 1 from EventLog e where e.order = o
                                  and e.eventName = PURCHASE and e.utmCampaign = c.utmCampaign)),
                (select coalesce(sum(i.lineTotal), 0) from OrderItem i join i.order o left join i.product p
                    where o.status = COMPLETED
                      and (:productType is null or p.type = :productType)
                      and o.completedAt >= :fromTime and o.completedAt < :toTime
                      and exists (select 1 from EventLog e where e.order = o
                                  and e.eventName = PURCHASE and e.utmCampaign = c.utmCampaign)))
            from Campaign c
            where :channel is null or c.channel = :channel
            order by c.startDate desc, c.id desc
            """)
    List<ResponseCampaignResult> findResults(LocalDate fromDate, LocalDate toDate,
                                             LocalDateTime fromTime, LocalDateTime toTime,
                                             ProductType productType, CampaignChannel channel);
}
