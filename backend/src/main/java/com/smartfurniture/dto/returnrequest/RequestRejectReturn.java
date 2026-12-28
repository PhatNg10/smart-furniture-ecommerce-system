package com.smartfurniture.dto.returnrequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Lý do nhân viên từ chối yêu cầu hoàn trả. */
public record RequestRejectReturn(
        @NotBlank
        @Size(max = 255)
        String rejectReason
) {
}
