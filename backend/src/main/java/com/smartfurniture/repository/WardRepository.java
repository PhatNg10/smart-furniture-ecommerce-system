package com.smartfurniture.repository;

import com.smartfurniture.entity.Ward;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Đọc danh mục phường, xã. */
public interface WardRepository extends JpaRepository<Ward, String> {

    List<Ward> findByProvinceCodeOrderByName(String provinceCode);
}
