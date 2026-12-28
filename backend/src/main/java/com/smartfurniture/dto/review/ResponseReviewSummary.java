package com.smartfurniture.dto.review;

/** Tổng hợp đánh giá của một sản phẩm. */
public record ResponseReviewSummary(
        long positiveCount,

        long negativeCount,

        // Mức đánh giá chung, ví dụ "Siêu tốt". Để trống nếu chưa có đánh giá
        String rating
) {
}
