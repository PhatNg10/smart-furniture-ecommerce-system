package com.smartfurniture.repository;

import com.smartfurniture.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Đọc ghi đánh giá sản phẩm. */
public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = "customer")
    Page<Review> findByProductIdOrderByCreatedAtDesc(Long productId, Pageable pageable);

    // Tìm đánh giá cũ của khách để cho sửa lại
    Optional<Review> findByCustomerIdAndProductId(Long customerId, Long productId);

    long countByProductIdAndPositive(Long productId, boolean positive);
}
