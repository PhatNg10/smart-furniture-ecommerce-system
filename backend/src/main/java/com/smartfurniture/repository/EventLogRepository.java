package com.smartfurniture.repository;

import com.smartfurniture.dto.report.ResponseSafetyAlert;
import com.smartfurniture.entity.EventLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Ghi hành vi của người xem trên website. */
public interface EventLogRepository extends JpaRepository<EventLog, Long> {

    // Lần xem website gần nhất của khách, để biết đơn hàng đến từ chiến dịch nào
    Optional<EventLog> findFirstByCustomerIdOrderByIdDesc(Long customerId);

    // Lượt truy cập gộp theo ngày, nguồn và thiết bị. Nguồn và thiết bị lấy từ hành vi đầu tiên của lượt đó,
    // vào từ quảng cáo thì nguồn là kênh của chiến dịch. Không lấy ngày toTime
    @Query(value = """
            select date(v.started_at) as visitDate, v.source as source, v.device_type as deviceType,
                   count(*) as visitCount, sum(v.pages) as pageCount, sum(v.viewed) as viewedCount,
                   sum(v.added) as cartCount, sum(v.checkout) as checkoutCount, sum(v.orders > 0) as purchaseCount,
                   sum(v.orders) as orderCount, sum(v.revenue) as revenue
            from (
                select s.started_at, s.pages, s.viewed, s.added, s.checkout, s.orders, f.device_type,
                       coalesce(c.channel, s.utm_source,
                           case when f.referrer is null
                                  or substring_index(f.referrer, '/', 3) = substring_index(f.page_url, '/', 3)
                                then 'DIRECT'
                                else substring_index(substring_index(f.referrer, '/', 3), '/', -1) end) as source,
                       coalesce((select sum(i.line_total) from event_log p
                                 join orders o on o.id = p.order_id and o.status = 'COMPLETED'
                                 join order_item i on i.order_id = o.id
                                 where s.orders > 0 and p.session_id = s.session_id and p.event_name = 'PURCHASE'), 0) as revenue
                from (
                    select e.session_id, min(e.id) as first_id, min(e.created_at) as started_at,
                           max(e.utm_source) as utm_source, max(e.utm_campaign) as utm_campaign,
                           count(distinct case when e.event_name in ('PAGE_VIEW', 'PRODUCT_VIEW')
                                               then e.page_url end) as pages,
                           max(e.product_id is not null or e.package_id is not null) as viewed,
                           max(e.event_name = 'ADD_TO_CART') as added,
                           max(e.event_name = 'BEGIN_CHECKOUT') as checkout,
                           count(distinct case when e.event_name = 'PURCHASE' then e.order_id end) as orders
                    from event_log e
                    where e.created_at >= :fromTime and e.created_at < :toTime
                    group by e.session_id
                ) s
                join event_log f on f.id = s.first_id
                left join campaign c on c.utm_campaign = s.utm_campaign
                where :channel is null or c.channel = :channel
            ) v
            group by visitDate, source, deviceType
            order by visitDate, source, deviceType
            """, nativeQuery = true)
    List<TrafficRow> findTraffic(LocalDateTime fromTime, LocalDateTime toTime, String channel);

    interface TrafficRow {
        LocalDate getVisitDate();

        String getSource();

        String getDeviceType();

        long getVisitCount();

        long getPageCount();

        long getViewedCount();

        long getCartCount();

        long getCheckoutCount();

        long getPurchaseCount();

        long getOrderCount();

        BigDecimal getRevenue();
    }

    // Những địa chỉ IP mở website từ quảng cáo quá nhiều lần, mỗi lượt truy cập tính một lần
    @Query("""
            select new com.smartfurniture.dto.report.ResponseSafetyAlert(
                com.smartfurniture.dto.report.AlertType.ABNORMAL_CLICK,
                e.ipAddress, count(distinct e.sessionId), min(e.createdAt), max(e.createdAt))
            from EventLog e
            where e.utmCampaign is not null and e.createdAt >= :fromTime
            group by e.ipAddress
            having count(distinct e.sessionId) >= :minCount
            order by count(distinct e.sessionId) desc
            """)
    List<ResponseSafetyAlert> findAbnormalClicks(LocalDateTime fromTime, long minCount);
}
