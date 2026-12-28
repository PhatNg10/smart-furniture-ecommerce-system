package com.smartfurniture.repository;

import com.smartfurniture.entity.Voucher;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/** Đọc ghi mã voucher. */
public interface VoucherRepository extends JpaRepository<Voucher, Integer> {

    @EntityGraph(attributePaths = "policy")
    Optional<Voucher> findByCode(String code);

    boolean existsByCode(String code);

    // Dùng một lượt. Trả về 0 nếu mã đã hết lượt
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Voucher v set v.usedCount = v.usedCount + 1 where v.id = :id and v.usedCount < v.usageLimit")
    int useOnce(Integer id);

    // Trả lại một lượt khi đơn hết hạn hoặc bị hủy
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Voucher v set v.usedCount = v.usedCount - 1 where v.id = :id and v.usedCount > 0")
    int giveBackOnce(Integer id);
}
