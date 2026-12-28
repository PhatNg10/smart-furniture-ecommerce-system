package com.smartfurniture.repository;

import com.smartfurniture.entity.Province;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Đọc danh mục tỉnh, thành phố. */
public interface ProvinceRepository extends JpaRepository<Province, String> {

    List<Province> findAllByOrderByName();
}
