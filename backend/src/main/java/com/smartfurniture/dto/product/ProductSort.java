package com.smartfurniture.dto.product;

import org.springframework.data.domain.Sort;

/** Cách sắp xếp danh sách sản phẩm. Giá xếp theo giá gốc, chưa trừ giảm giá. */
public enum ProductSort {
    NEWEST(Sort.by("id").descending()),
    PRICE_ASC(Sort.by("price").ascending().and(Sort.by("id"))),
    PRICE_DESC(Sort.by("price").descending().and(Sort.by("id")));

    private final Sort sort;

    ProductSort(Sort sort) {
        this.sort = sort;
    }

    public Sort toSort() {
        return sort;
    }
}
