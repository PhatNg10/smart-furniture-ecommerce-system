package com.smartfurniture.service;

import com.smartfurniture.entity.SalePackage;
import com.smartfurniture.entity.SaleProduct;
import com.smartfurniture.repository.SalePackageRepository;
import com.smartfurniture.repository.SaleProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/** Tính giá sau giảm. */
@Service
@RequiredArgsConstructor
public class PriceService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final SaleProductRepository saleProductRepository;
    private final SalePackageRepository salePackageRepository;

    /** Phần trăm đang giảm của từng sản phẩm. Sản phẩm không giảm giá thì không có trong kết quả. */
    public Map<Long, Integer> findProductDiscounts(Collection<Long> productIds) {
        Map<Long, Integer> discounts = new HashMap<>();
        if (!productIds.isEmpty()) {
            for (SaleProduct sale : saleProductRepository.findRunning(productIds, LocalDateTime.now())) {
                discounts.put(sale.getProduct().getId(), sale.getDiscountPercent());
            }
        }
        return discounts;
    }

    /** Phần trăm đang giảm của từng gói căn hộ. */
    public Map<Integer, Integer> findPackageDiscounts(Collection<Integer> packageIds) {
        Map<Integer, Integer> discounts = new HashMap<>();
        if (!packageIds.isEmpty()) {
            for (SalePackage sale : salePackageRepository.findRunning(packageIds, LocalDateTime.now())) {
                discounts.put(sale.getApartmentPackage().getId(), sale.getDiscountPercent());
            }
        }
        return discounts;
    }

    public BigDecimal salePrice(BigDecimal price, int discountPercent) {
        return percentOf(price, 100 - discountPercent);
    }

    /** Lấy một số phần trăm của số tiền, làm tròn đến đồng. */
    public BigDecimal percentOf(BigDecimal amount, int percent) {
        return amount.multiply(BigDecimal.valueOf(percent)).divide(HUNDRED, 0, RoundingMode.HALF_UP);
    }
}
