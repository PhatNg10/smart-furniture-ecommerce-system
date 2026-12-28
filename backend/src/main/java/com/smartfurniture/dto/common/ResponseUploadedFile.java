package com.smartfurniture.dto.common;

/** Đường dẫn của file vừa tải lên, dùng để gửi lại khi lưu sản phẩm hoặc gói. */
public record ResponseUploadedFile(
        String url
) {
}
