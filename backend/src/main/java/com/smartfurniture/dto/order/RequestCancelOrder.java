package com.smartfurniture.dto.order;

import com.smartfurniture.entity.enums.CancelReason;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

/** Yêu cầu hủy đơn của khách hoặc nhân viên. */
public record RequestCancelOrder(
        // Để trống nếu người hủy không muốn chọn lý do
        CancelReason reason,

        // Bắt buộc ghi khi chọn "Lý do khác"
        @Size(max = 255)
        String note
) {

    @AssertTrue(message = "Hãy ghi rõ lý do khác")
    public boolean isNotePresentForOther() {
        return reason != CancelReason.OTHER || (note != null && !note.isBlank());
    }
}
