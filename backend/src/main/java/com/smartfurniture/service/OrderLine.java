package com.smartfurniture.service;

import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Product;

import java.math.BigDecimal;

/** Một món đang được tính tiền, chỉ có một trong hai: sản phẩm hoặc gói căn hộ. */
public record OrderLine(
        Product product,
        ApartmentPackage apartmentPackage,
        int quantity,
        BigDecimal unitPrice,
        int discountPercent,
        // Thành tiền đã trừ giảm giá, chưa trừ voucher
        BigDecimal lineTotal,
        BigDecimal voucherDiscount
) {

    public String name() {
        return product != null ? product.getName() : apartmentPackage.getName();
    }

    public boolean isActive() {
        return product != null ? product.isActive() : apartmentPackage.isActive();
    }

    public boolean isInStock() {
        return stockQty() >= quantity;
    }

    /** Số lượng tối đa còn mua được. */
    public int stockQty() {
        return product != null ? product.getStockQty() : ApartmentPackageService.stockQty(apartmentPackage);
    }

    // Gói căn hộ luôn phải đặt cọc
    public boolean isDepositRequired() {
        return product == null || product.isRequiresDeposit();
    }

    /** Tiền khách phải trả cho món này, đã trừ voucher. */
    public BigDecimal payable() {
        return lineTotal.subtract(voucherDiscount);
    }

    public OrderLine withVoucherDiscount(BigDecimal newVoucherDiscount) {
        return new OrderLine(product, apartmentPackage, quantity, unitPrice, discountPercent, lineTotal,
                newVoucherDiscount);
    }
}
