package com.smartfurniture.dto.chatsession;

/** Tình trạng trực chat của nhân viên, để mở lại trang vẫn thấy việc đang làm. */
public record ResponseStaffChatState(
        boolean online,

        // Yêu cầu đang chờ nhân viên này trả lời, để trống nếu không có
        ResponseChatRequest request,

        // Phiên đang tiếp, để trống nếu không có
        ResponseChatSession activeSession
) {
}
