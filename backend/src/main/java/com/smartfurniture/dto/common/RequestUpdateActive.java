package com.smartfurniture.dto.common;

import jakarta.validation.constraints.NotNull;

/** Yêu cầu khóa hoặc mở khóa một tài khoản. */
public record RequestUpdateActive(
        // true là mở khóa, false là khóa
        @NotNull
        Boolean active
) {
}
