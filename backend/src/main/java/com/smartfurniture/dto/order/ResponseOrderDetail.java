package com.smartfurniture.dto.order;

import com.smartfurniture.dto.returnrequest.ResponseReturn;
import com.smartfurniture.entity.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Thông tin đầy đủ của đơn hàng. */
public record ResponseOrderDetail(
        Long id,

        String orderCode,

        OrderStatus status,

        List<ResponseOrderItem> items,

        String receiverName,

        String receiverPhone,

        // Địa chỉ đầy đủ, gồm phường và tỉnh
        String address,

        String voucherCode,

        BigDecimal shippingFee,

        BigDecimal totalAmount,

        CheckoutMethod checkoutMethod,

        BigDecimal paidAmount,

        BigDecimal remainingAmount,

        LocalDate installDate,

        LocalDateTime estimatedArrivalAt,

        LocalDateTime createdAt,

        LocalDateTime completedAt,

        boolean invoiceAvailable,

        // Để trống nếu đơn không bị hủy
        ResponseOrderCancellation cancellation,

        List<ResponseReturn> returnRequests
) {
}
