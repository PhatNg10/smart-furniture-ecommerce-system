package com.smartfurniture.dto.returnrequest;

import com.smartfurniture.entity.enums.ReturnReason;
import com.smartfurniture.entity.enums.ReturnStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Một yêu cầu hoàn trả và kết quả duyệt. */
public record ResponseReturn(
        Long id,

        Long orderId,

        String orderCode,

        String receiverName,

        String receiverPhone,

        ReturnStatus status,

        ReturnReason reason,

        // Câu hiện trên màn hình của lý do
        String reasonLabel,

        String note,

        List<ResponseReturnMedia> media,

        // Số tiền khách được nhận lại nếu yêu cầu được chấp nhận
        BigDecimal refundAmount,

        String rejectReason,

        LocalDateTime createdAt,

        LocalDateTime resolvedAt
) {
}
