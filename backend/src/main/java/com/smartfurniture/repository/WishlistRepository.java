package com.smartfurniture.repository;

import com.smartfurniture.entity.Wishlist;
import com.smartfurniture.entity.WishlistId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

/** Đọc ghi danh sách sản phẩm yêu thích của khách. */
public interface WishlistRepository extends JpaRepository<Wishlist, WishlistId> {

    @EntityGraph(attributePaths = "product")
    List<Wishlist> findByCustomerIdOrderByAddedAtDesc(Long customerId);

    // Những khách cần gửi email khi sản phẩm giảm giá: đã đồng ý nhận email và chưa được báo về đợt giảm này
    @EntityGraph(attributePaths = {"customer", "product"})
    @Query("""
            select w from Wishlist w
            where w.product.id = :productId
              and w.customer.emailOptIn = true and w.customer.active = true
              and (w.notifiedAt is null or w.notifiedAt < :saleStartAt)
            """)
    List<Wishlist> findToNotify(Long productId, LocalDateTime saleStartAt);
}
