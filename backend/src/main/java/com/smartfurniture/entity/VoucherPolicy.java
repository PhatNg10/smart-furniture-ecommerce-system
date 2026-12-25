package com.smartfurniture.entity;

import com.smartfurniture.entity.enums.ProductType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Quy định của mã giảm giá: giảm bao nhiêu phần trăm, đơn tối thiểu, giảm tối đa. */
@Entity
@Table(name = "voucher_policy")
@Getter
@Setter
@NoArgsConstructor
public class VoucherPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, columnDefinition = "TINYINT")
    private Integer discountPercent;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal minOrderValue;

    @Column(precision = 12, scale = 0)
    private BigDecimal maxDiscountAmount;

    // Loại sản phẩm được giảm, để trống nếu áp dụng cho mọi loại
    @Enumerated(EnumType.STRING)
    private ProductType productType;
}
