package com.smartfurniture.dto.order;

import com.smartfurniture.dto.customer.ResponseCustomer;
import com.smartfurniture.dto.payment.ResponsePayment;

import java.math.BigDecimal;
import java.util.List;

/** Thông tin đơn hàng cho nhân viên, có thêm khách đặt, vị trí giao và các khoản tiền. */
public record ResponseStaffOrderDetail(
        ResponseOrderDetail order,

        ResponseCustomer customer,

        // Nhân viên lập đơn, để trống nếu khách tự đặt trên website
        String staffName,

        BigDecimal lat,

        BigDecimal lng,

        String installTeamName,

        List<ResponsePayment> payments,
        // Số tiền còn phải hoàn cho khách, 0 nếu không phải hoàn
        BigDecimal refundDue
) {
}
