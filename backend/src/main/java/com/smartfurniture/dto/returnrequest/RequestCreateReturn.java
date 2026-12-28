package com.smartfurniture.dto.returnrequest;

import com.smartfurniture.entity.enums.ReturnReason;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Lý do và ghi chú khách nhập khi yêu cầu hoàn trả. Ảnh và video được gửi kèm dạng file. */
public record RequestCreateReturn(
        @NotNull
        ReturnReason reason,

        // Bắt buộc ghi khi chọn "Lý do khác"
        @Size(max = 255)
        String note
) {

    @AssertTrue(message = "Hãy ghi rõ lý do khác")
    public boolean isNotePresentForOther() {
        return reason != ReturnReason.OTHER || (note != null && !note.isBlank());
    }
}
