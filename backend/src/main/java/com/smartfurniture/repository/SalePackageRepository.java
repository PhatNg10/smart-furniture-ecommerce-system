package com.smartfurniture.repository;

import com.smartfurniture.entity.SalePackage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/** Đọc ghi các đợt giảm giá của gói căn hộ. */
public interface SalePackageRepository extends JpaRepository<SalePackage, Integer> {

    // Các đợt đang giảm giá tại thời điểm truyền vào
    @Query("""
            select s from SalePackage s
            where s.apartmentPackage.id in :packageIds and s.startAt <= :time and s.endAt > :time
            """)
    List<SalePackage> findRunning(Collection<Integer> packageIds, LocalDateTime time);

    // Các đợt chưa kết thúc bị trùng thời gian, để một gói căn hộ không có hai đợt giảm giá cùng lúc
    @Query("""
            select s from SalePackage s
            where s.apartmentPackage.id = :packageId and s.startAt < :endAt and s.endAt > :startAt
            order by s.startAt
            """)
    List<SalePackage> findOverlap(Integer packageId, LocalDateTime startAt, LocalDateTime endAt);
}
