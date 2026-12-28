package com.smartfurniture.dto.product;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** Yêu cầu tăng hoặc giảm số lượng tồn của sản phẩm. */
public record RequestChangeStock(
        // Số cộng thêm vào tồn kho: 10 là nhập thêm 10, -2 là bớt 2
        @NotNull
        Integer change
) {

    @AssertTrue(message = "Số lượng thay đổi phải khác 0")
    public boolean isChangeNotZero() {
        return change == null || change != 0;
    }
}
