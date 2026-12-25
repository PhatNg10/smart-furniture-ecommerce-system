package com.smartfurniture.entity;

import java.io.Serializable;

/** Khóa chính của Wishlist, gồm khách hàng và sản phẩm. */
public record WishlistId(Long customer, Long product) implements Serializable {
}
