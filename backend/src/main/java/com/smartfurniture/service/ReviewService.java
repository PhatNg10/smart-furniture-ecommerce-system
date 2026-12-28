package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.review.RequestSaveReview;
import com.smartfurniture.dto.review.ResponseReview;
import com.smartfurniture.dto.review.ResponseReviewSummary;
import com.smartfurniture.entity.Review;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Xem và gửi đánh giá sản phẩm. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private static final int PAGE_SIZE = 10;

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    public ResponsePage<ResponseReview> getReviews(Long productId, int page) {
        return ResponsePage.from(reviewRepository
                .findByProductIdOrderByCreatedAtDesc(productId, PageRequest.of(page, PAGE_SIZE))
                .map(this::toResponse));
    }

    public ResponseReviewSummary getSummary(Long productId) {
        long positive = reviewRepository.countByProductIdAndPositive(productId, true);
        long negative = reviewRepository.countByProductIdAndPositive(productId, false);
        return new ResponseReviewSummary(positive, negative, rating(positive, negative));
    }

    /** Đánh giá của chính khách, để hiện lại trong form khi sửa. */
    public ResponseReview getMine(Long customerId, Long productId) {
        return reviewRepository.findByCustomerIdAndProductId(customerId, productId).map(this::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chưa đánh giá sản phẩm này"));
    }

    /** Gửi đánh giá, hoặc sửa lại nếu khách đã đánh giá sản phẩm này. */
    @Transactional
    public ResponseReview save(Long customerId, Long productId, RequestSaveReview form) {
        if (!orderRepository.hasPurchased(customerId, productId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Chỉ khách đã mua và nhận sản phẩm mới được đánh giá");
        }
        Review review = reviewRepository.findByCustomerIdAndProductId(customerId, productId).orElseGet(() -> {
            Review created = new Review();
            created.setCustomer(customerRepository.getReferenceById(customerId));
            created.setProduct(productRepository.getReferenceById(productId));
            return created;
        });
        review.setPositive(form.positive());
        review.setComment(ProductService.blankToNull(form.comment()));
        return toResponse(reviewRepository.save(review));
    }

    // Mức đánh giá theo phần chênh giữa số lượt tốt và không tốt, tính trên tổng số lượt
    private String rating(long positive, long negative) {
        long total = positive + negative;
        if (total == 0) {
            return null;
        }
        boolean good = positive >= negative;
        double difference = (double) Math.abs(positive - negative) / total;
        if (difference < 0.1) {
            return "Trung bình";
        }
        if (difference < 0.4) {
            return good ? "Tốt" : "Không tốt";
        }
        if (difference < 0.7) {
            return good ? "Siêu tốt" : "Rất không tốt";
        }
        return good ? "Phải mua" : "Không đáng mua";
    }

    private ResponseReview toResponse(Review review) {
        return new ResponseReview(review.getId(), maskName(review.getCustomer().getUsername()), review.isPositive(),
                review.getComment(), review.getCreatedAt());
    }

    // Giữ hai ký tự đầu và hai ký tự cuối, tên đăng nhập có ít nhất 4 ký tự
    private String maskName(String username) {
        if (username.length() <= 4) {
            return username.charAt(0) + "***";
        }
        return username.substring(0, 2) + "***" + username.substring(username.length() - 2);
    }
}
