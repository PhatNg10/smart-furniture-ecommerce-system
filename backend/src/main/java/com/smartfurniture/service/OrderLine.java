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
        BigDecimal lineTotal
) {

    public String name() {
        return product != null ? product.getName() : apartmentPackage.getName();
    }

    public boolean isActive() {
        return product != null ? product.isActive() : apartmentPackage.isActive();
    }

    public boolean isInStock() {
        return product != null
                ? product.getStockQty() >= quantity
                : ApartmentPackageService.isInStock(apartmentPackage, quantity);
    }

    // Gói căn hộ luôn phải đặt cọc
    public boolean isDepositRequired() {
        return product == null || product.isRequiresDeposit();
    }

    public OrderLine withPrice(int newDiscountPercent, BigDecimal newLineTotal) {
        return new OrderLine(product, apartmentPackage, quantity, unitPrice, newDiscountPercent, newLineTotal);
    }
}
