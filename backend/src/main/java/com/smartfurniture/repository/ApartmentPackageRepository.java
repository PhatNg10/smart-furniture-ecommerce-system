package com.smartfurniture.repository;

import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.enums.ApartmentType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Đọc ghi gói căn hộ. Phòng và sản phẩm trong gói được lưu theo gói. */
public interface ApartmentPackageRepository extends JpaRepository<ApartmentPackage, Integer> {

    Optional<ApartmentPackage> findBySlugAndActiveTrue(String slug);

    // Khóa gói lại trong lúc sửa, để hai người sửa cùng lúc phải chạy lần lượt
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ApartmentPackage a where a.id = :id")
    Optional<ApartmentPackage> findByIdForUpdate(Integer id);

    boolean existsBySlug(String slug);

    Page<ApartmentPackage> findByActiveTrue(Pageable pageable);

    Page<ApartmentPackage> findByActiveTrueAndApartmentType(ApartmentType apartmentType, Pageable pageable);

    // Đường dẫn của mọi mục đang bán, để ghi vào sitemap
    @Query("select p.slug from ApartmentPackage p where p.active = true order by p.id")
    List<String> findActiveSlugs();
}
