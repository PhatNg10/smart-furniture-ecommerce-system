package com.smartfurniture.repository;

import com.smartfurniture.dto.report.ResponseSafetyAlert;
import com.smartfurniture.entity.OrderCancellation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Đọc ghi thông tin hủy đơn. */
public interface OrderCancellationRepository extends JpaRepository<OrderCancellation, Long> {

    // Những khách tự hủy nhiều đơn trong khoảng thời gian, dùng cho giám sát an toàn
    @Query("""
            select new com.smartfurniture.dto.report.ResponseSafetyAlert(
                com.smartfurniture.dto.report.AlertType.ABNORMAL_CANCEL,
                c.email, count(x), min(x.createdAt), max(x.createdAt))
            from OrderCancellation x join x.order o join o.customer c
            where x.cancelledBy = CUSTOMER and x.createdAt >= :fromTime
            group by c.email
            having count(x) >= :minCount
            order by count(x) desc
            """)
    List<ResponseSafetyAlert> findAbnormalCancels(LocalDateTime fromTime, long minCount);
}
