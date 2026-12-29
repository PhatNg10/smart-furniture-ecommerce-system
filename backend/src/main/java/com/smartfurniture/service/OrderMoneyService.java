package com.smartfurniture.service;

import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.OrderItem;
import com.smartfurniture.entity.Payment;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.PaymentMethod;
import com.smartfurniture.entity.enums.PaymentStatus;
import com.smartfurniture.entity.enums.PaymentType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Tính các khoản tiền của một đơn từ các món và các lần thanh toán. */
@Service
public class OrderMoneyService {

    /** Tiền hàng đã trừ giảm giá, chưa trừ voucher. */
    public BigDecimal itemsTotal(Order order) {
        return payable(order).add(voucherDiscount(order));
    }

    public BigDecimal voucherDiscount(Order order) {
        return order.getItems().stream().map(OrderItem::getVoucherDiscount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Tiền hàng khách phải trả, đã trừ voucher. */
    public BigDecimal payable(Order order) {
        return order.getItems().stream().map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal total(Order order) {
        return payable(order).add(order.getShippingFee());
    }

    public BigDecimal paid(List<Payment> payments) {
        return sumPaid(payments, payment -> payment.getType() != PaymentType.REFUND);
    }

    /** Số tiền còn phải hoàn: đơn hủy hoặc hết hạn thì hoàn hết, đơn hoàn trả thì trừ phí vận chuyển. */
    public BigDecimal refundDue(Order order, List<Payment> payments) {
        BigDecimal refunded = sumPaid(payments, payment -> payment.getType() == PaymentType.REFUND);
        return switch (order.getStatus()) {
            case CANCELLED, EXPIRED -> paid(payments).subtract(refunded);
            case RETURNED -> payable(order).subtract(refunded);
            default -> BigDecimal.ZERO;
        };
    }

    /** Khách nhập được tài khoản nhận hoàn khi đã trả tiền và cửa hàng chưa hoàn lần nào. */
    public boolean isRefundAccountOpen(List<Payment> payments) {
        return paid(payments).signum() > 0
                && sumPaid(payments, payment -> payment.getType() == PaymentType.REFUND).signum() == 0;
    }

    /** Khoản khách phải chuyển trước bằng VietQR. Đơn COD không cần đặt cọc thì không có. */
    public Optional<Payment> findPrepayment(List<Payment> payments) {
        return payments.stream().filter(payment -> payment.getMethod() == PaymentMethod.VIETQR).findFirst();
    }

    /** Hóa đơn tải được khi đã nhận khoản trả trước, hoặc ngay sau khi đặt nếu không phải trả trước. */
    public boolean isInvoiceAvailable(Order order, List<Payment> payments) {
        return findPrepayment(payments)
                .map(payment -> payment.getStatus() == PaymentStatus.PAID)
                .orElse(order.getStatus() != OrderStatus.PENDING_PAYMENT);
    }

    private BigDecimal sumPaid(List<Payment> payments, Predicate<Payment> condition) {
        return payments.stream()
                .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
                .filter(condition)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
