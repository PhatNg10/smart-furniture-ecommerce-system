package com.smartfurniture.controller.staff;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.order.RequestCancelOrder;
import com.smartfurniture.dto.order.RequestCreateStoreOrder;
import com.smartfurniture.dto.order.RequestPreviewStoreOrder;
import com.smartfurniture.dto.order.RequestSearchOrder;
import com.smartfurniture.dto.order.RequestUpdateOrderStatus;
import com.smartfurniture.dto.order.ResponseOrderPreview;
import com.smartfurniture.dto.order.ResponseOrderSummary;
import com.smartfurniture.dto.order.ResponseStaffOrderDetail;
import com.smartfurniture.dto.payment.RequestRecordRefund;
import com.smartfurniture.dto.payment.ResponsePaymentQr;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.InvoiceService;
import com.smartfurniture.service.OrderDetailService;
import com.smartfurniture.service.OrderProcessService;
import com.smartfurniture.service.OrderService;
import com.smartfurniture.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Nhân viên lập đơn tại cửa hàng và xử lý đơn hàng. */
@RestController
@RequestMapping("/api/staff/orders")
@RequiredArgsConstructor
public class StaffOrderController {

    private final OrderService orderService;
    private final OrderDetailService orderDetailService;
    private final OrderProcessService orderProcessService;
    private final PaymentService paymentService;
    private final InvoiceService invoiceService;

    @GetMapping
    ResponsePage<ResponseOrderSummary> search(@Valid @ModelAttribute RequestSearchOrder filter,
                                              @RequestParam(defaultValue = "0") @Min(0) int page) {
        return orderDetailService.search(filter, page);
    }

    @GetMapping("/{id}")
    ResponseStaffOrderDetail getDetail(@PathVariable Long id) {
        return orderDetailService.getForStaff(id);
    }

    @PostMapping("/preview")
    ResponseOrderPreview preview(@Valid @RequestBody RequestPreviewStoreOrder form) {
        return orderService.previewAtStore(form);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseStaffOrderDetail create(@AuthenticationPrincipal CurrentUser staff,
                                    @Valid @RequestBody RequestCreateStoreOrder form) {
        return orderDetailService.getForStaff(orderService.createAtStore(form, staff));
    }

    @GetMapping("/{id}/payment-qr")
    ResponsePaymentQr getPaymentQr(@PathVariable Long id) {
        return paymentService.getQrForStaff(id);
    }

    @GetMapping("/{id}/invoice")
    ResponseEntity<byte[]> downloadInvoice(@PathVariable Long id) {
        return invoiceService.createForStaff(id).toResponse();
    }

    @PatchMapping("/{id}/status")
    ResponseStaffOrderDetail updateStatus(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long id,
                                          @Valid @RequestBody RequestUpdateOrderStatus form) {
        orderProcessService.updateStatus(id, form, staff);
        return orderDetailService.getForStaff(id);
    }

    @PostMapping("/{id}/cancel")
    ResponseStaffOrderDetail cancel(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long id,
                                    @Valid @RequestBody RequestCancelOrder form) {
        orderProcessService.cancelByStaff(id, form, staff);
        return orderDetailService.getForStaff(id);
    }

    @PostMapping("/{id}/refund")
    ResponseStaffOrderDetail recordRefund(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long id,
                                          @Valid @RequestBody RequestRecordRefund form) {
        orderProcessService.recordRefund(id, form, staff);
        return orderDetailService.getForStaff(id);
    }
}
