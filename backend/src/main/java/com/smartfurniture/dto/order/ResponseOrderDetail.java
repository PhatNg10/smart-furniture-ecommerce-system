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

        // Lời dặn khi giao hàng, để trống nếu không có
        String note,

        String voucherCode,

        // Tiền hàng đã trừ giảm giá, chưa trừ voucher
        BigDecimal itemsTotal,

        BigDecimal voucherDiscount,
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

        // Mã kiểm tra hóa đơn, để trống nếu chưa có hóa đơn
        String verifyCode,

        // Để trống nếu đơn không bị hủy
        ResponseOrderCancellation cancellation,

        List<ResponseReturn> returnRequests,

        // Số tiền cửa hàng còn phải hoàn, 0 nếu không phải hoàn
        BigDecimal refundDue,

        // Đúng khi khách được nhập hoặc sửa tài khoản nhận tiền hoàn
        boolean refundAccountEditable,

        // Để trống nếu khách chưa nhập
        ResponseRefundAccount refundAccount
) {
}
