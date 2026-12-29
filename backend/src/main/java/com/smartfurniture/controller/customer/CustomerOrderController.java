package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.order.RequestCancelOrder;
import com.smartfurniture.dto.order.RequestCreateOrder;
import com.smartfurniture.dto.order.RequestPreviewOrder;
import com.smartfurniture.dto.order.RequestRefundAccount;
import com.smartfurniture.dto.order.ResponseOrderDetail;
import com.smartfurniture.dto.order.ResponseOrderPreview;
import com.smartfurniture.dto.order.ResponseOrderSummary;
import com.smartfurniture.dto.payment.ResponsePaymentQr;
import com.smartfurniture.dto.returnrequest.RequestCreateReturn;
import com.smartfurniture.dto.returnrequest.ResponseReturn;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.InvoiceService;
import com.smartfurniture.service.OrderDetailService;
import com.smartfurniture.service.OrderProcessService;
import com.smartfurniture.service.OrderService;
import com.smartfurniture.service.PaymentService;
import com.smartfurniture.service.ReturnService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Khách đặt hàng, xem, hủy và yêu cầu hoàn trả đơn của mình. */
@RestController
@RequestMapping("/api/customer/orders")
@RequiredArgsConstructor
public class CustomerOrderController {

    private final OrderService orderService;
    private final OrderDetailService orderDetailService;
    private final OrderProcessService orderProcessService;
    private final PaymentService paymentService;
    private final InvoiceService invoiceService;
    private final ReturnService returnService;

    @PostMapping("/preview")
    ResponseOrderPreview preview(@AuthenticationPrincipal CurrentUser user,
                                 @Valid @RequestBody RequestPreviewOrder form) {
        return orderService.preview(user.id(), form);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseOrderDetail create(@AuthenticationPrincipal CurrentUser user,
                               @Valid @RequestBody RequestCreateOrder form) {
        return orderDetailService.getForCustomer(orderService.create(user.id(), form), user.id());
    }

    @GetMapping
    ResponsePage<ResponseOrderSummary> getMine(@AuthenticationPrincipal CurrentUser user,
                                               @RequestParam(defaultValue = "0") @Min(0) int page) {
        return orderDetailService.getMine(user.id(), page);
    }

    @GetMapping("/{id}")
    ResponseOrderDetail getDetail(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return orderDetailService.getForCustomer(id, user.id());
    }

    @GetMapping("/{id}/payment-qr")
    ResponsePaymentQr getPaymentQr(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return paymentService.getQrForCustomer(id, user.id());
    }

    @GetMapping("/{id}/invoice")
    ResponseEntity<byte[]> downloadInvoice(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return invoiceService.createForCustomer(id, user.id()).toResponse();
    }

    @PostMapping("/{id}/cancel")
    ResponseOrderDetail cancel(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                               @Valid @RequestBody RequestCancelOrder form) {
        orderProcessService.cancelByCustomer(id, form, user);
        return orderDetailService.getForCustomer(id, user.id());
    }

    @PutMapping("/{id}/refund-account")
    ResponseOrderDetail saveRefundAccount(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                          @Valid @RequestBody RequestRefundAccount form) {
        orderProcessService.saveRefundAccount(id, form, user);
        return orderDetailService.getForCustomer(id, user.id());
    }

    // Gửi dạng multipart: lý do, ghi chú và các file trong phần "files"
    @PostMapping(path = "/{id}/returns", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ResponseReturn requestReturn(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                                 @Valid @ModelAttribute RequestCreateReturn form,
                                 @RequestPart(required = false) List<MultipartFile> files) {
        return returnService.create(id, user.id(), form, files == null ? List.of() : files);
    }
}
