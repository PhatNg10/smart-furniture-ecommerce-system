package com.smartfurniture.repository;

import com.smartfurniture.dto.installslot.ResponseAvailableDate;
import com.smartfurniture.entity.InstallSlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Đọc ghi lịch lắp đặt. */
public interface InstallSlotRepository extends JpaRepository<InstallSlot, Long> {

    // Các ngày còn đội trống để khách chọn
    @Query("""
            select new com.smartfurniture.dto.installslot.ResponseAvailableDate(s.workDate, count(s))
            from InstallSlot s
            where s.order is null and s.team.active = true and s.workDate between :fromDate and :toDate
            group by s.workDate
            order by s.workDate
            """)
    List<ResponseAvailableDate> findAvailableDates(LocalDate fromDate, LocalDate toDate);

    // Lấy một đội còn trống trong ngày và khóa lại, để hai khách không giữ cùng một chỗ
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InstallSlot> findFirstByWorkDateAndOrderIsNullAndTeamActiveTrueOrderByTeamId(LocalDate workDate);

    @EntityGraph(attributePaths = "team")
    Optional<InstallSlot> findByOrderId(Long orderId);

    @EntityGraph(attributePaths = {"team", "order"})
    List<InstallSlot> findByWorkDateBetweenOrderByWorkDateAscTeamIdAsc(LocalDate fromDate, LocalDate toDate);

    // Kiểm tra trước khi tạo lịch cho những ngày mới
    boolean existsByWorkDateAndTeamId(LocalDate workDate, Integer teamId);
}
