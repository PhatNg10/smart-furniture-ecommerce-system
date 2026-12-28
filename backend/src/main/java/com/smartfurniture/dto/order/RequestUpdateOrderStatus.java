package com.smartfurniture.dto.order;

import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.PaymentMethod;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** Yêu cầu của nhân viên chuyển đơn sang bước tiếp theo. */
public record RequestUpdateOrderStatus(
        @NotNull
        OrderStatus status,

        // Cách khách trả phần còn lại, chỉ cần khi hoàn tất đơn COD
        PaymentMethod collectedBy
) {

    @AssertTrue(message = "Chỉ chuyển được sang đã xác nhận, đang giao hoặc hoàn tất")
    public boolean isStatusAllowed() {
        return status == null || status == OrderStatus.CONFIRMED
                || status == OrderStatus.DELIVERING || status == OrderStatus.COMPLETED;
    }

    @AssertTrue(message = "Khách trả phần còn lại bằng tiền mặt hoặc chuyển khoản")
    public boolean isCollectedByAllowed() {
        return collectedBy != PaymentMethod.VIETQR;
    }
}
