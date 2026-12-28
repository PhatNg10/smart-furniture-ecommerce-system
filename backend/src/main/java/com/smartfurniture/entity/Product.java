package com.smartfurniture.entity;

import com.smartfurniture.entity.enums.ProductType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Sản phẩm nội thất đang bán: giá, kích thước, chất liệu, số lượng tồn kho. */
// Chỉ ghi các cột có thay đổi, để hai người sửa hai cột khác nhau cùng lúc không ghi đè nhau
@DynamicUpdate
@Entity
@Table(name = "product")
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductType type;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal price;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal lengthCm;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal widthCm;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal heightCm;

    @Column(nullable = false, length = 100)
    private String material;

    @Column(nullable = false, length = 50)
    private String color;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    private String modelUrl;

    @Column(nullable = false)
    private Integer stockQty;

    @Column(nullable = false)
    private boolean requiresDeposit;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder")
    private List<ProductImage> images = new ArrayList<>();
}
