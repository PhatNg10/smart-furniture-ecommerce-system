package com.smartfurniture.repository;

import com.smartfurniture.dto.product.RequestSearchProduct;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.enums.ProductType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Đọc ghi sản phẩm. */
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySlugAndActiveTrue(String slug);

    // Khóa sản phẩm lại trong lúc sửa, để hai người sửa cùng lúc phải chạy lần lượt
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(Long id);

    boolean existsBySlug(String slug);

    // Tìm và lọc sản phẩm đang bán, điều kiện nào để trống thì bỏ qua. Giá lọc theo giá gốc, chưa trừ giảm giá
    @Query("""
            select p from Product p
            where p.active = true
              and (:#{#filter.keyword()} is null or p.name like concat('%', :#{#filter.keyword()}, '%'))
              and (:#{#filter.type()} is null or p.type = :#{#filter.type()})
              and (:#{#filter.minPrice()} is null or p.price >= :#{#filter.minPrice()})
              and (:#{#filter.maxPrice()} is null or p.price <= :#{#filter.maxPrice()})
              and (:#{#filter.maxLengthCm()} is null or p.lengthCm <= :#{#filter.maxLengthCm()})
              and (:#{#filter.maxWidthCm()} is null or p.widthCm <= :#{#filter.maxWidthCm()})
              and (:#{#filter.maxHeightCm()} is null or p.heightCm <= :#{#filter.maxHeightCm()})
              and (:#{#filter.material()} is null or p.material like concat('%', :#{#filter.material()}, '%'))
              and (:#{#filter.color()} is null or p.color like concat('%', :#{#filter.color()}, '%'))
            """)
    Page<Product> search(RequestSearchProduct filter, Pageable pageable);

    // Quản trị viên xem cả sản phẩm đã ngừng bán, điều kiện nào để trống thì bỏ qua
    @Query("""
            select p from Product p
            where (:keyword is null or p.name like concat('%', :keyword, '%'))
              and (:type is null or p.type = :type)
              and (:active is null or p.active = :active)
            """)
    Page<Product> searchForAdmin(String keyword, ProductType type, Boolean active, Pageable pageable);

    // Cộng thêm (số dương) hoặc bớt (số âm) tồn kho. Trả về 0 nếu không đủ hàng để bớt
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Product p set p.stockQty = p.stockQty + :change where p.id = :id and p.stockQty + :change >= 0")
    int changeStock(Long id, int change);

    // Đường dẫn của mọi mục đang bán, để ghi vào sitemap
    @Query("select p.slug from Product p where p.active = true order by p.id")
    List<String> findActiveSlugs();
}
