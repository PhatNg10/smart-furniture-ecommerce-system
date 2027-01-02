package com.smartfurniture.repository;

import com.smartfurniture.entity.Voucher;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Đọc ghi mã voucher. */
public interface VoucherRepository extends JpaRepository<Voucher, Integer> {

    // Một mã có thể đã được tạo lại nhiều lần, voucher mới nhất đứng trước
    @EntityGraph(attributePaths = "policy")
    List<Voucher> findByCodeOrderByIdDesc(String code);

    // Mã này có voucher khác đang bật và chưa hết hạn không
    @Query("""
            select count(v) > 0 from Voucher v
            where v.code = :code and v.active = true and v.endAt > :time and v.id <> :exceptId
            """)
    boolean existsActive(String code, LocalDateTime time, Integer exceptId);

    // Dùng một lượt. Trả về 0 nếu mã đã hết lượt
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Voucher v set v.usedCount = v.usedCount + 1 where v.id = :id and v.usedCount < v.usageLimit")
    int useOnce(Integer id);

    // Trả lại một lượt khi đơn hết hạn hoặc bị hủy
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Voucher v set v.usedCount = v.usedCount - 1 where v.id = :id and v.usedCount > 0")
    int giveBackOnce(Integer id);

    // Voucher đang bật sắp có hiệu lực, để báo trước cho khách
    @EntityGraph(attributePaths = "policy")
    @Query("""
            select v from Voucher v
            where v.active = true and v.startAt > :fromTime and v.startAt <= :toTime
            order by v.startAt
            """)
    List<Voucher> findStartingBetween(LocalDateTime fromTime, LocalDateTime toTime);
}
