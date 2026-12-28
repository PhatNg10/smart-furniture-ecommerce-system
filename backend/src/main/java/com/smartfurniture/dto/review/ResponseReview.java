package com.smartfurniture.dto.review;

import java.time.LocalDateTime;

/** Một đánh giá hiện trên trang sản phẩm. */
public record ResponseReview(
        Long id,

        // Tên đã che bớt, ví dụ "ng***an", để không lộ tên đăng nhập của khách
        String reviewerName,

        boolean positive,

        String comment,

        LocalDateTime createdAt
) {
}
