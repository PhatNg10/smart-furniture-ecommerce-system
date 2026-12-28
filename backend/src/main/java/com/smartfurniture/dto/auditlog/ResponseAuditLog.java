package com.smartfurniture.dto.auditlog;

import java.time.LocalDateTime;
import java.util.Map;

/** Một dòng nhật ký thao tác nhạy cảm. */
public record ResponseAuditLog(
        Long id,

        // Tên đăng nhập của người thực hiện, để trống nếu không xác định được
        String actor,

        String action,

        String targetType,

        Long targetId,

        Map<String, Object> detail,

        String ipAddress,

        LocalDateTime createdAt
) {
}
