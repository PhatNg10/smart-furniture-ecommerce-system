package com.smartfurniture.dto.chatsession;

/** Loại thông báo gửi qua WebSocket trong lúc chat. */
public enum ChatEventType {
    // Gửi cho nhân viên: có khách cần tư vấn
    REQUEST,
    // Gửi cho nhân viên: yêu cầu đã hết hạn hoặc khách không chờ nữa
    REQUEST_ENDED,
    // Nhân viên đã nhận, hai bên bắt đầu chat
    ACCEPTED,
    MESSAGE,
    CLOSED,
    // Gửi cho khách: không có nhân viên nào nhận
    MISSED
}
