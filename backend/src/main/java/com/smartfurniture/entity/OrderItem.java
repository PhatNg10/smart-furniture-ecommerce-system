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

    // Mua lẻ thì chỉ có sản phẩm. Mua gói thì có một dòng chỉ ghi gói và có giá,
    // kèm mỗi món trong gói một dòng ghi cả hai, bốn cột tiền để trống
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "package_id")
    private ApartmentPackage apartmentPackage;

    @Column(nullable = false)
    private Integer quantity;

    @Column(precision = 12, scale = 0)
    private BigDecimal unitPrice;

    @Column(columnDefinition = "TINYINT")
    private Integer discountPercent;

    // Phần voucher đã trừ vào dòng này
    @Column(precision = 12, scale = 0)
    private BigDecimal voucherDiscount = BigDecimal.ZERO;
    // Thành tiền của dòng này, đã trừ giảm giá và voucher
    @Column(precision = 12, scale = 0)
    private BigDecimal lineTotal;

    /** Dòng này là một món nằm trong gói đã mua, không tính tiền riêng. */
    public boolean isInPackage() {
        return product != null && apartmentPackage != null;
    }
}
