package com.smartfurniture.service;

import com.smartfurniture.config.AppProperties;
import com.smartfurniture.dto.order.ResponseOrderDetail;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.InstallSlot;
import com.smartfurniture.repository.InstallSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/** Gửi email về đơn hàng: xác nhận, đổi trạng thái, kết quả hoàn trả và nhắc ngày giao. */
@Service
@RequiredArgsConstructor
public class OrderEmailService {

    private final OrderDetailService orderDetailService;
    private final InstallSlotRepository installSlotRepository;
    private final EmailService emailService;
    private final AppProperties properties;

    /** Chạy ở nền sau khi đơn đã lưu, nên máy chủ email lỗi cũng không ảnh hưởng đến đơn. */
    @Async
    @TransactionalEventListener
    public void sendOrderChanged(OrderChanged event) {
        String title = switch (event.status()) {
            case DEPOSITED -> "Đặt hàng thành công";
            case DELIVERING -> "Đơn hàng đang được giao";
            case COMPLETED -> "Đơn hàng đã hoàn tất";
            case CANCELLED -> "Đơn hàng đã được hủy";
            default -> null;
        };
        if (title != null) {
            send(event.orderId(), event.customerId(), event.email(), title, Map.of("kind", event.status().name()));
        }
    }

    @Async
    @TransactionalEventListener
    public void sendReturnResolved(ReturnResolved event) {
        if (event.rejectReason() == null) {
            send(event.orderId(), event.customerId(), event.email(), "Yêu cầu hoàn trả đã được chấp nhận",
                    Map.of("kind", "RETURN_APPROVED"));
        } else {
            send(event.orderId(), event.customerId(), event.email(), "Yêu cầu hoàn trả không được chấp nhận",
                    Map.of("kind", "RETURN_REJECTED", "rejectReason", event.rejectReason()));
        }
    }

    /** Nhắc các khách có lịch giao và lắp đặt vào ngày mai, mỗi đơn một lần. */
    public void sendInstallReminders() {
        for (InstallSlot slot : installSlotRepository.findToRemind(LocalDate.now().plusDays(1))) {
            Customer customer = slot.getOrder().getCustomer();
            if (!send(slot.getOrder().getId(), customer.getId(), customer.getEmail(),
                    "Ngày mai giao và lắp đặt", Map.of("kind", "INSTALL_REMINDER"))) {
                // Máy chủ email đang lỗi, lần chạy sau sẽ gửi tiếp
                return;
            }
            installSlotRepository.markReminded(slot.getId(), LocalDateTime.now());
        }
    }

    private boolean send(Long orderId, Long customerId, String email, String title, Map<String, Object> details) {
        ResponseOrderDetail order = orderDetailService.getForCustomer(orderId, customerId);
        Map<String, Object> variables = new HashMap<>(details);
        variables.put("title", title);
        variables.put("order", order);
        variables.put("orderUrl", properties.frontendUrl() + "/orders.html?id=" + orderId);
        variables.put("invoiceUrl", order.verifyCode() == null ? null
                : properties.frontendUrl() + "/invoices/" + order.verifyCode());
        return emailService.send(email, title + " - " + order.orderCode(), "email/order", variables);
    }
}
