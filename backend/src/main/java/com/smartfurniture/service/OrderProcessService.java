package com.smartfurniture.service;

import com.smartfurniture.dto.order.RequestCancelOrder;
import com.smartfurniture.dto.order.RequestRefundAccount;
import com.smartfurniture.dto.order.RequestUpdateOrderStatus;
import com.smartfurniture.dto.payment.RequestRecordRefund;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.OrderCancellation;
import com.smartfurniture.entity.Payment;
import com.smartfurniture.entity.enums.CancelReason;
import com.smartfurniture.entity.enums.CancelledBy;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.PaymentMethod;
import com.smartfurniture.entity.enums.PaymentStatus;
import com.smartfurniture.entity.enums.PaymentType;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.OrderCancellationRepository;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.PaymentRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Chuyển trạng thái, hủy, cho hết hạn và hoàn tiền đơn hàng. */
@Service
@RequiredArgsConstructor
@Transactional
public class OrderProcessService {

    private static final Set<OrderStatus> CANCELLABLE = Set.of(OrderStatus.PENDING_PAYMENT, OrderStatus.DEPOSITED,
            OrderStatus.CONFIRMED, OrderStatus.DELIVERING);

    // Đơn phải đi lần lượt từng bước: trạng thái mới và trạng thái phải có trước đó
    private static final Map<OrderStatus, OrderStatus> PREVIOUS_STATUS = Map.of(
            OrderStatus.CONFIRMED, OrderStatus.DEPOSITED,
            OrderStatus.DELIVERING, OrderStatus.CONFIRMED,
            OrderStatus.COMPLETED, OrderStatus.DELIVERING);

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderCancellationRepository orderCancellationRepository;
    private final OrderStockService orderStockService;
    private final OrderMoneyService orderMoneyService;
    private final InstallSlotService installSlotService;
    private final AuditLogService auditLogService;

    /** Nhân viên chuyển đơn sang bước tiếp theo. */
    public void updateStatus(Long orderId, RequestUpdateOrderStatus form, CurrentUser staff) {
        Order order = lock(orderId);
        if (order.getStatus() != PREVIOUS_STATUS.get(form.status())) {
            throw new ApiException(HttpStatus.CONFLICT, "Đơn đang ở trạng thái khác, hãy tải lại trang");
        }
        if (form.status() == OrderStatus.COMPLETED) {
            collectFinalPayment(orderId, form.collectedBy());
            order.setCompletedAt(LocalDateTime.now());
        }
        order.setStatus(form.status());
        auditLogService.write(AuditAction.UPDATE_ORDER_STATUS, staff, AuditLogService.ORDER, orderId,
                Map.of("status", form.status().name()));
    }

    public void cancelByCustomer(Long orderId, RequestCancelOrder form, CurrentUser customer) {
        if (form.reason() == CancelReason.UNREACHABLE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "reason", "Lý do này chỉ dành cho nhân viên");
        }
        orderRepository.findByIdForUpdate(orderId)
                .filter(order -> order.getCustomer().getId().equals(customer.id()))
                .orElseThrow(OrderDetailService::notFound);
        cancel(orderId, form, CancelledBy.CUSTOMER);
        auditLogService.write(AuditAction.CANCEL_ORDER, customer, AuditLogService.ORDER, orderId, null);
    }

    public void cancelByStaff(Long orderId, RequestCancelOrder form, CurrentUser staff) {
        cancel(orderId, form, CancelledBy.STAFF);
        auditLogService.write(AuditAction.CANCEL_ORDER, staff, AuditLogService.ORDER, orderId, null);
    }

    /** Đơn quá hạn chuyển khoản: trả lại hàng, voucher và chỗ lắp. */
    public void expire(Long orderId) {
        Order order = lock(orderId);
        // Tiền có thể vừa đến ngay trước khi khóa được đơn
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return;
        }
        giveBackAll(order);
        lock(orderId).setStatus(OrderStatus.EXPIRED);
        closePendingPayments(orderId, PaymentStatus.EXPIRED);
    }

    /** Khách nhập hoặc sửa tài khoản nhận tiền hoàn. */
    public void saveRefundAccount(Long orderId, RequestRefundAccount form, CurrentUser customer) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .filter(item -> item.getCustomer().getId().equals(customer.id()))
                .orElseThrow(OrderDetailService::notFound);
        if (!orderMoneyService.isRefundAccountOpen(paymentRepository.findByOrderIdOrderById(orderId))) {
            throw new ApiException(HttpStatus.CONFLICT, "Đơn này không có khoản tiền nào chờ hoàn");
        }
        order.setRefundBank(form.bank().strip());
        order.setRefundAccountNumber(form.accountNumber());
        order.setRefundAccountName(form.accountName().strip());
        auditLogService.write(AuditAction.UPDATE_REFUND_ACCOUNT, customer, AuditLogService.ORDER, orderId, null);
    }

    /** Ghi nhận đã chuyển tiền hoàn cho khách. */
    public void recordRefund(Long orderId, RequestRecordRefund form, CurrentUser staff) {
        Order order = lock(orderId);
        BigDecimal amount = orderMoneyService.refundDue(order, paymentRepository.findByOrderIdOrderById(orderId));
        if (amount.signum() <= 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Đơn này không còn khoản nào phải hoàn");
        }
        String bankTxnId = ProductService.blankToNull(form.bankTxnId());
        if (bankTxnId != null && paymentRepository.existsByBankTxnId(bankTxnId)) {
            throw new ApiException(HttpStatus.CONFLICT, "bankTxnId", "Mã giao dịch này đã được ghi nhận");
        }
        Payment refund = new Payment();
        refund.setOrder(order);
        refund.setType(PaymentType.REFUND);
        refund.setMethod(form.method());
        refund.setAmount(amount);
        refund.setBankTxnId(bankTxnId);
        refund.setStatus(PaymentStatus.PAID);
        refund.setPaidAt(LocalDateTime.now());
        paymentRepository.save(refund);
        auditLogService.write(AuditAction.RECORD_REFUND, staff, AuditLogService.ORDER, orderId,
                Map.of("amount", amount));
    }

    private void cancel(Long orderId, RequestCancelOrder form, CancelledBy cancelledBy) {
        Order order = lock(orderId);
        if (!CANCELLABLE.contains(order.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Đơn này không thể hủy nữa");
        }
        giveBackAll(order);

        order = lock(orderId);
        order.setStatus(OrderStatus.CANCELLED);
        closePendingPayments(orderId, PaymentStatus.FAILED);
        OrderCancellation cancellation = new OrderCancellation();
        cancellation.setOrder(order);
        cancellation.setReason(form.reason());
        cancellation.setNote(ProductService.blankToNull(form.note()));
        cancellation.setCancelledBy(cancelledBy);
        orderCancellationRepository.save(cancellation);
    }

    private void giveBackAll(Order order) {
        Integer voucherId = order.getVoucher() == null ? null : order.getVoucher().getId();
        orderStockService.giveBackProducts(orderStockService.countProducts(order));
        if (voucherId != null) {
            orderStockService.giveBackVoucher(voucherId);
        }
        installSlotService.release(order.getId());
    }

    private void closePendingPayments(Long orderId, PaymentStatus status) {
        paymentRepository.findByOrderIdOrderById(orderId).stream()
                .filter(payment -> payment.getStatus() == PaymentStatus.PENDING)
                .forEach(payment -> payment.setStatus(status));
    }

    // Đơn COD: ghi nhận phần còn lại khách trả lúc nhận hàng. Đơn QR đã trả đủ từ trước nên bỏ qua
    private void collectFinalPayment(Long orderId, PaymentMethod collectedBy) {
        List<Payment> pending = paymentRepository.findByOrderIdOrderById(orderId).stream()
                .filter(payment -> payment.getType() == PaymentType.FINAL
                        && payment.getStatus() == PaymentStatus.PENDING)
                .toList();
        if (!pending.isEmpty() && collectedBy == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "collectedBy", "Hãy chọn cách khách trả phần còn lại");
        }
        for (Payment payment : pending) {
            payment.setMethod(collectedBy);
            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidAt(LocalDateTime.now());
        }
    }

    private Order lock(Long orderId) {
        return orderRepository.findByIdForUpdate(orderId).orElseThrow(OrderDetailService::notFound);
    }
}
