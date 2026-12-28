package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.order.ResponseInvoiceCheck;
import com.smartfurniture.service.OrderDetailService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Kiểm tra hóa đơn khi quét mã QR, không cần đăng nhập. */
@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final OrderDetailService orderDetailService;

    @GetMapping("/{verifyCode}")
    ResponseInvoiceCheck check(@PathVariable String verifyCode) {
        return orderDetailService.checkInvoice(verifyCode);
    }
}
