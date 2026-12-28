package com.smartfurniture.service;

import com.smartfurniture.dto.product.ResponseProductSummary;
import com.smartfurniture.entity.Wishlist;
import com.smartfurniture.entity.WishlistId;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Danh sách sản phẩm yêu thích của khách. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public List<ResponseProductSummary> getAll(Long customerId) {
        return productService.toSummaries(wishlistRepository.findByCustomerIdOrderByAddedAtDesc(customerId).stream()
                .map(Wishlist::getProduct)
                .filter(product -> product.isActive())
                .toList());
    }

    @Transactional
    public void add(Long customerId, Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
        }
        if (wishlistRepository.existsById(new WishlistId(customerId, productId))) {
            return;
        }
        Wishlist wishlist = new Wishlist();
        wishlist.setCustomer(customerRepository.getReferenceById(customerId));
        wishlist.setProduct(productRepository.getReferenceById(productId));
        wishlistRepository.save(wishlist);
    }

    @Transactional
    public void remove(Long customerId, Long productId) {
        wishlistRepository.deleteById(new WishlistId(customerId, productId));
    }
}
