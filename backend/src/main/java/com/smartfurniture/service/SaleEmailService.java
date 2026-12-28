package com.smartfurniture.service;

import com.smartfurniture.config.AppProperties;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.SaleProduct;
import com.smartfurniture.entity.Wishlist;
import com.smartfurniture.repository.SaleProductRepository;
import com.smartfurniture.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

/** Báo cho khách khi sản phẩm yêu thích được giảm giá. */
@Service
@RequiredArgsConstructor
public class SaleEmailService {

    private final SaleProductRepository saleProductRepository;
    private final WishlistRepository wishlistRepository;
    private final PriceService priceService;
    private final EmailService emailService;
    private final AppProperties properties;

    /** Mỗi khách nhận một email cho mỗi đợt giảm giá của sản phẩm. */
    public void sendAll() {
        for (SaleProduct sale : saleProductRepository.findAllRunning(LocalDateTime.now())) {
            if (!sale.getProduct().isActive()) {
                continue;
            }
            for (Wishlist wishlist : wishlistRepository.findToNotify(sale.getProduct().getId(), sale.getStartAt())) {
                if (!send(wishlist, sale)) {
                    // Máy chủ email đang lỗi, lần chạy sau sẽ gửi tiếp
                    return;
                }
                wishlist.setNotifiedAt(LocalDateTime.now());
                wishlistRepository.save(wishlist);
            }
        }
    }

    private boolean send(Wishlist wishlist, SaleProduct sale) {
        Product product = wishlist.getProduct();
        return emailService.send(wishlist.getCustomer().getEmail(), product.getName() + " đang giảm giá", "email/sale",
                Map.of("productName", product.getName(),
                        "oldPrice", OrderPriceService.formatMoney(product.getPrice()),
                        "newPrice", OrderPriceService.formatMoney(
                                priceService.salePrice(product.getPrice(), sale.getDiscountPercent())),
                        "discountPercent", sale.getDiscountPercent(),
                        "endAt", sale.getEndAt(),
                        "productUrl", properties.frontendUrl() + "/products/" + product.getSlug()));
    }
}
