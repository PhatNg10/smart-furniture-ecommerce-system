package com.smartfurniture.dto.common;

import org.springframework.data.domain.Page;

import java.util.List;

/** Một trang của danh sách dài, kèm tổng số dòng để giao diện vẽ nút chuyển trang. */
public record ResponsePage<T>(
        List<T> content,
        // Số trang, bắt đầu từ 0
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public static <T> ResponsePage<T> from(Page<T> page) {
        return new ResponsePage<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
