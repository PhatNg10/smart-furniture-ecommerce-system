package com.smartfurniture.repository;

import com.smartfurniture.entity.Cart;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Đọc ghi giỏ hàng. Các dòng trong giỏ được lưu theo giỏ. */
public interface CartRepository extends JpaRepository<Cart, Long> {

    @EntityGraph(attributePaths = {"items", "items.product", "items.apartmentPackage"})
    Optional<Cart> findByCustomerId(Long customerId);
}
