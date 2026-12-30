package com.smartfurniture.dto.chatsession;

import java.time.LocalDate;

/** Điều kiện lọc lịch sử chat. Trường nào để trống thì không lọc theo trường đó. */
public record RequestSearchChat(
        // Họ tên, tên đăng nhập, email hoặc số điện thoại của khách
        String customer,

        // Khoảng ngày bắt đầu cuộc chat
        LocalDate fromDate,

        LocalDate toDate
) {
}
