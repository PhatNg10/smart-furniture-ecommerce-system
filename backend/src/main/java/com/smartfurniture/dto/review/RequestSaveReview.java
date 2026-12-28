package com.smartfurniture.dto.review;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Đánh giá khách gửi hoặc sửa lại cho một sản phẩm đã mua. */
public record RequestSaveReview(
        // true là tốt, false là không tốt
        @NotNull
        Boolean positive,

        @Size(max = 2000)
        String comment
) {
}
