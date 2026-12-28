package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.product.ProductSort;
import com.smartfurniture.dto.product.RequestSearchProduct;
import com.smartfurniture.dto.product.ResponseProductDetail;
import com.smartfurniture.dto.product.ResponseProductSummary;
import com.smartfurniture.dto.review.ResponseReview;
import com.smartfurniture.service.ProductService;
import com.smartfurniture.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Khách xem sản phẩm, không cần đăng nhập. */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ReviewService reviewService;

    @GetMapping
    ResponsePage<ResponseProductSummary> search(@Valid @ModelAttribute RequestSearchProduct filter,
                                                @RequestParam(defaultValue = "NEWEST") ProductSort sort,
                                                @RequestParam(defaultValue = "0") @Min(0) int page) {
        return productService.search(filter, sort, page);
    }

    @GetMapping("/{slug}")
    ResponseProductDetail getDetail(@PathVariable String slug) {
        return productService.getDetail(slug);
    }

    @GetMapping("/{id}/reviews")
    ResponsePage<ResponseReview> getReviews(@PathVariable Long id,
                                            @RequestParam(defaultValue = "0") @Min(0) int page) {
        return reviewService.getReviews(id, page);
    }
}
