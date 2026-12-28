package com.smartfurniture.dto.common;

/** Một lựa chọn trong danh sách cho người dùng chọn, ví dụ một lý do hủy đơn. */
public record ResponseOption(
        // Giá trị gửi lại cho hệ thống khi chọn
        String value,

        // Câu hiện trên màn hình
        String label
) {
}
