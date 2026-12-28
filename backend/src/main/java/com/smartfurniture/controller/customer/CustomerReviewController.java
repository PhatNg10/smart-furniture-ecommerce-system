package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.review.RequestSaveReview;
import com.smartfurniture.dto.review.ResponseReview;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Khách đánh giá sản phẩm đã mua. */
@RestController
@RequestMapping("/api/customer/products/{productId}/review")
@RequiredArgsConstructor
public class CustomerReviewController {

    private final ReviewService reviewService;

    @GetMapping
    ResponseReview getMine(@AuthenticationPrincipal CurrentUser user, @PathVariable Long productId) {
        return reviewService.getMine(user.id(), productId);
    }

    @PutMapping
    ResponseReview save(@AuthenticationPrincipal CurrentUser user, @PathVariable Long productId,
                        @Valid @RequestBody RequestSaveReview form) {
        return reviewService.save(user.id(), productId, form);
    }
}
