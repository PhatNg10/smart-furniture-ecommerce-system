package com.smartfurniture.entity;

import com.smartfurniture.entity.enums.ApartmentType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Gói nội thất trọn bộ cho một loại căn hộ (studio, 1, 2, 3 phòng ngủ), bán theo một giá chung. */
@Entity
@Table(name = "package")
@Getter
@Setter
@NoArgsConstructor
public class ApartmentPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApartmentType apartmentType;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal areaM2;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal packagePrice;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String imageUrl;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "apartmentPackage", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PackageRoom> rooms = new ArrayList<>();
}
