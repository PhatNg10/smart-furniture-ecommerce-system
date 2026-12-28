package com.smartfurniture.dto.returnrequest;

import com.smartfurniture.entity.enums.ReturnMediaType;

/** Một ảnh hoặc video khách gửi kèm yêu cầu hoàn trả. */
public record ResponseReturnMedia(
        ReturnMediaType type,
        String url
) {
}
