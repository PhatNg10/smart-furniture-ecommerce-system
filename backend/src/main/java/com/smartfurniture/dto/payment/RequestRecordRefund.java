package com.smartfurniture.dto.payment;

import com.smartfurniture.entity.enums.PaymentMethod;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Yêu cầu của nhân viên ghi nhận đã chuyển tiền hoàn cho khách. Số tiền do hệ thống tính. */
public record RequestRecordRefund(
        @NotNull
        PaymentMethod method,

        // Mã giao dịch ngân hàng, để trống nếu hoàn bằng tiền mặt
        @Size(max = 50)
        String bankTxnId
) {

    @AssertTrue(message = "Hoàn tiền bằng tiền mặt hoặc chuyển khoản")
    public boolean isMethodAllowed() {
        return method != PaymentMethod.VIETQR;
    }
}
