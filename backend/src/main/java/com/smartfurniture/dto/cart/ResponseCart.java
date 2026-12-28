package com.smartfurniture.dto.cart;

import java.math.BigDecimal;
import java.util.List;

/** Giỏ hàng của khách. */
public record ResponseCart(
        List<ResponseCartItem> items,
        BigDecimal totalAmount
) {
}
