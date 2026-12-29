package com.smartfurniture.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Một dòng trong đơn hàng: sản phẩm hoặc gói đã mua, số lượng và giá tại lúc đặt. */
@Entity
@Table(name = "order_item")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // Chỉ có một trong hai: sản phẩm hoặc gói căn hộ
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "package_id")
    private ApartmentPackage apartmentPackage;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal unitPrice;

    @Column(nullable = false, columnDefinition = "TINYINT")
    private Integer discountPercent;

    // Phần voucher đã trừ vào dòng này
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal voucherDiscount = BigDecimal.ZERO;
    // Thành tiền của dòng này, đã trừ giảm giá và voucher
    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal lineTotal;
}
