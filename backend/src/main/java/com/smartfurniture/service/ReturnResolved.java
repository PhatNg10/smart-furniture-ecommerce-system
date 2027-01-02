package com.smartfurniture.service;

/** Báo yêu cầu hoàn trả vừa được duyệt hoặc từ chối. rejectReason để trống nếu được duyệt. */
public record ReturnResolved(Long orderId, Long customerId, String email, String rejectReason) {
}
