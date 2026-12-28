package com.smartfurniture.controller;

import com.smartfurniture.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Nhận thông báo có tiền vào từ SePay. */
@RestController
@RequestMapping("/api/webhooks/sepay")
@RequiredArgsConstructor
public class SepayWebhookController {

    private final PaymentService paymentService;

    // Nhận nội dung ở dạng chữ gốc vì chữ ký được tính trên đúng từng ký tự SePay gửi
    @PostMapping
    Map<String, Boolean> receive(@RequestBody String body,
                                 @RequestHeader(name = "X-SePay-Signature", required = false) String signature,
                                 @RequestHeader(name = "X-SePay-Timestamp", required = false) String timestamp) {
        paymentService.receiveWebhook(body, signature, timestamp);
        return Map.of("success", true);
    }
}
