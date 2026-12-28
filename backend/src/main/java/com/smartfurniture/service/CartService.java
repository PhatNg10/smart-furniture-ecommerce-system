package com.smartfurniture.service;

import com.smartfurniture.dto.cart.ResponseCart;
import com.smartfurniture.dto.cart.ResponseCartItem;
import com.smartfurniture.dto.common.RequestItem;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Cart;
import com.smartfurniture.entity.CartItem;
import com.smartfurniture.entity.Product;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.CartRepository;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Giỏ hàng của khách. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ApartmentPackageRepository packageRepository;
    private final OrderPriceService orderPriceService;
    private final PriceService priceService;

    public ResponseCart get(Long customerId) {
        return cartRepository.findByCustomerId(customerId).map(this::toResponse)
                .orElseGet(() -> new ResponseCart(List.of(), OrderPriceService.sum(List.of())));
    }

    /** Thêm các món vào giỏ, món đã có thì cộng thêm số lượng. */
    @Transactional
    public ResponseCart add(Long customerId, List<RequestItem> items) {
        // Khóa dòng của khách để bấm thêm hai lần liên tiếp không tạo ra hai dòng trùng nhau
        customerRepository.findByIdForUpdate(customerId).orElseThrow();
        Cart cart = cartRepository.findByCustomerId(customerId).orElseGet(() -> {
            Cart created = new Cart();
            created.setCustomer(customerRepository.getReferenceById(customerId));
            return cartRepository.save(created);
        });
        for (RequestItem item : items) {
            addItem(cart, item);
        }
        cartRepository.flush();
        return toResponse(cart);
    }

    @Transactional
    public ResponseCart updateQuantity(Long customerId, Long itemId, int quantity) {
        Cart cart = findCart(customerId);
        findItem(cart, itemId).setQuantity(quantity);
        return toResponse(cart);
    }

    @Transactional
    public ResponseCart removeItem(Long customerId, Long itemId) {
        Cart cart = findCart(customerId);
        cart.getItems().remove(findItem(cart, itemId));
        return toResponse(cart);
    }

    private void addItem(Cart cart, RequestItem form) {
        for (CartItem item : cart.getItems()) {
            boolean sameProduct = item.getProduct() != null && item.getProduct().getId().equals(form.productId());
            boolean samePackage = item.getApartmentPackage() != null
                    && item.getApartmentPackage().getId().equals(form.packageId());
            if (sameProduct || samePackage) {
                item.setQuantity(item.getQuantity() + form.quantity());
                return;
            }
        }
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setQuantity(form.quantity());
        if (form.productId() != null) {
            item.setProduct(productRepository.findById(form.productId()).filter(Product::isActive)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm")));
        } else {
            item.setApartmentPackage(packageRepository.findById(form.packageId()).filter(ApartmentPackage::isActive)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy gói căn hộ")));
        }
        cart.getItems().add(item);
    }

    private Cart findCart(Long customerId) {
        return cartRepository.findByCustomerId(customerId).orElseThrow(this::itemNotFound);
    }

    private CartItem findItem(Cart cart, Long itemId) {
        return cart.getItems().stream().filter(item -> Objects.equals(item.getId(), itemId)).findFirst()
                .orElseThrow(this::itemNotFound);
    }

    private ApiException itemNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy món này trong giỏ hàng");
    }

    private ResponseCart toResponse(Cart cart) {
        List<OrderLine> lines = orderPriceService.fromCart(cart.getItems());
        List<ResponseCartItem> items = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            items.add(toItem(cart.getItems().get(i).getId(), lines.get(i)));
        }
        return new ResponseCart(items, OrderPriceService.sum(lines));
    }

    private ResponseCartItem toItem(Long id, OrderLine line) {
        Product product = line.product();
        ApartmentPackage item = line.apartmentPackage();
        return new ResponseCartItem(id,
                product == null ? null : product.getId(),
                item == null ? null : item.getId(),
                line.name(),
                product == null ? item.getSlug() : product.getSlug(),
                product == null ? item.getImageUrl() : ProductService.firstImage(product),
                line.unitPrice(), line.discountPercent(),
                priceService.salePrice(line.unitPrice(), line.discountPercent()),
                line.quantity(), line.lineTotal(), line.isActive() && line.isInStock());
    }
}
