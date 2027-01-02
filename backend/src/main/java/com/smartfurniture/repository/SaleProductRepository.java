package com.smartfurniture.repository;

import com.smartfurniture.entity.SaleProduct;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/** Đọc ghi các đợt giảm giá của sản phẩm. */
public interface SaleProductRepository extends JpaRepository<SaleProduct, Integer> {

    // Các đợt đang giảm giá tại thời điểm truyền vào
    @Query("""
            select s from SaleProduct s
            where s.product.id in :productIds and s.startAt <= :time and s.endAt > :time
            """)
    List<SaleProduct> findRunning(Collection<Long> productIds, LocalDateTime time);

    // Mọi đợt đang giảm giá, dùng để gửi email báo khách
    @EntityGraph(attributePaths = "product")
    @Query("select s from SaleProduct s where s.startAt <= :time and s.endAt > :time order by s.id")
    List<SaleProduct> findAllRunning(LocalDateTime time);

    // Các đợt chưa kết thúc bị trùng thời gian, để một sản phẩm không có hai đợt giảm giá cùng lúc
    @Query("""
            select s from SaleProduct s
            where s.product.id = :productId and s.startAt < :endAt and s.endAt > :startAt
            order by s.startAt
            """)
    List<SaleProduct> findOverlap(Long productId, LocalDateTime startAt, LocalDateTime endAt);
}
