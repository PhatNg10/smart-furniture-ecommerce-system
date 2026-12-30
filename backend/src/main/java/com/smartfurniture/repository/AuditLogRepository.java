package com.smartfurniture.repository;

import com.smartfurniture.dto.report.ResponseSafetyAlert;
import com.smartfurniture.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Đọc ghi nhật ký các thao tác nhạy cảm. */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Quản trị viên xem nhật ký, để trống loại thao tác thì lấy tất cả
    @EntityGraph(attributePaths = {"customer", "staff"})
    @Query("""
            select a from AuditLog a
            where (:action is null or a.action = :action)
              and a.createdAt >= :fromTime and a.createdAt < :toTime
            """)
    Page<AuditLog> search(String action, LocalDateTime fromTime, LocalDateTime toTime, Pageable pageable);

    // Số lần xảy ra một loại thao tác trong từng ngày
    @Query("""
            select cast(a.createdAt as LocalDate), count(a) from AuditLog a
            where a.action = :action and a.createdAt >= :fromTime and a.createdAt < :toTime
            group by cast(a.createdAt as LocalDate)
            """)
    List<Object[]> countByDate(String action, LocalDateTime fromTime, LocalDateTime toTime);

    // Những địa chỉ IP đăng nhập sai nhiều lần. action là tên thao tác đăng nhập sai trong nhật ký
    @Query("""
            select new com.smartfurniture.dto.report.ResponseSafetyAlert(
                com.smartfurniture.dto.report.AlertType.ABNORMAL_LOGIN,
                a.ipAddress, count(a), min(a.createdAt), max(a.createdAt))
            from AuditLog a
            where a.action = :action and a.createdAt >= :fromTime
            group by a.ipAddress
            having count(a) >= :minCount
            order by count(a) desc
            """)
    List<ResponseSafetyAlert> findAbnormalLogins(String action, LocalDateTime fromTime, long minCount);
}
