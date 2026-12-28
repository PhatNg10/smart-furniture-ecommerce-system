package com.smartfurniture.dto.common;

import java.util.Map;

/** Thông báo lỗi trả về khi yêu cầu không thực hiện được. */
public record ResponseError(
        String message,

        // Lỗi của từng trường nhập, ví dụ phone: "Số điện thoại gồm 10 chữ số". Trống nếu lỗi không thuộc trường nào
        Map<String, String> fieldErrors
) {
}
