package com.smartfurniture.repository;

import com.smartfurniture.dto.report.ResponseSafetyAlert;
import com.smartfurniture.entity.EventLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Ghi hành vi của người xem trên website. */
public interface EventLogRepository extends JpaRepository<EventLog, Long> {

    // Lần xem website gần nhất của khách, để biết đơn hàng đến từ chiến dịch nào
    Optional<EventLog> findFirstByCustomerIdOrderByIdDesc(Long customerId);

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
