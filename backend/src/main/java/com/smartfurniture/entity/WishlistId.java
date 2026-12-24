package com.smartfurniture.entity;

import java.io.Serializable;

// Khóa ghép của Wishlist
public record WishlistId(Long customer, Long product) implements Serializable {
}
