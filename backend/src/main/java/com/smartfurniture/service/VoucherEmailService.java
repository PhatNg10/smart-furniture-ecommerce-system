package com.smartfurniture.service;

import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Voucher;
import com.smartfurniture.entity.VoucherEmail;
import com.smartfurniture.entity.VoucherPolicy;
import com.smartfurniture.config.AppProperties;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.VoucherEmailRepository;
import com.smartfurniture.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Báo cho khách đã đồng ý nhận email khi voucher còn 1 ngày nữa là có hiệu lực. */
@Service
@RequiredArgsConstructor
public class VoucherEmailService {

    private final VoucherRepository voucherRepository;
    private final CustomerRepository customerRepository;
    private final VoucherEmailRepository voucherEmailRepository;
    private final EmailService emailService;
    private final AppProperties properties;

    /** Mỗi khách nhận một email cho mỗi voucher. */
    public void sendAll() {
        LocalDateTime now = LocalDateTime.now();
        for (Voucher voucher : voucherRepository.findStartingBetween(now, now.plusDays(1))) {
            List<Customer> customers = customerRepository.findToNotifyVoucher(voucher.getId());
            for (Customer customer : customers) {
                if (!send(voucher, customer)) {
                    // Máy chủ email đang lỗi, lần chạy sau sẽ gửi tiếp
                    return;
                }
                VoucherEmail sent = new VoucherEmail();
                sent.setVoucher(voucher);
                sent.setCustomer(customer);
                voucherEmailRepository.save(sent);
            }
        }
    }

    private boolean send(Voucher voucher, Customer customer) {
        VoucherPolicy policy = voucher.getPolicy();
        Map<String, Object> variables = new HashMap<>();
        variables.put("code", voucher.getCode());
        variables.put("discountPercent", voucher.getDiscountPercent());
        variables.put("startAt", voucher.getStartAt());
        variables.put("endAt", voucher.getEndAt());
        variables.put("usageLimit", voucher.getUsageLimit());
        variables.put("minOrderValue", policy.getMinOrderValue().signum() == 0 ? null : policy.getMinOrderValue());
        variables.put("maxDiscountAmount", policy.getMaxDiscountAmount());
        variables.put("productType", policy.getProductType() == null ? null : policy.getProductType().getLabel());
        variables.put("shopUrl", properties.frontendUrl() + "/shop.html");
        return emailService.send(customer.getEmail(), "Voucher " + voucher.getCode() + " giảm "
                + voucher.getDiscountPercent() + "% sắp bắt đầu", "email/voucher", variables);
    }
}
