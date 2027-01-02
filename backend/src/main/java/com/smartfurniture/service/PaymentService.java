package com.smartfurniture.service;

import com.smartfurniture.client.OpenRouteServiceClient;
import com.smartfurniture.config.AppProperties;
import com.smartfurniture.dto.payment.RequestSepayWebhook;
import com.smartfurniture.dto.payment.ResponsePaymentQr;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.Payment;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.PaymentStatus;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tạo mã VietQR và ghi nhận tiền vào do SePay báo. */
@Service
@RequiredArgsConstructor
public class PaymentService {

    // Thông báo gửi cách hiện tại quá 5 phút thì bỏ qua, tránh người khác gửi lại thông báo cũ
    private static final long MAX_TIME_DIFFERENCE_SECONDS = 300;
    private static final Pattern ORDER_CODE = Pattern.compile("NT[0-9]{6}[2-9A-HJ-NP-Z]{5}");

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderMoneyService orderMoneyService;
    private final OrderStockService orderStockService;
    private final InstallSlotService installSlotService;
    private final ShippingService shippingService;
    private final OpenRouteServiceClient routeClient;
    private final EventLogService eventLogService;
    private final AuditLogService auditLogService;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transaction;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public ResponsePaymentQr getQrForCustomer(Long orderId, Long customerId) {
        return getQr(orderRepository.findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(OrderDetailService::notFound));
    }

    @Transactional(readOnly = true)
    public ResponsePaymentQr getQrForStaff(Long orderId) {
        return getQr(orderRepository.findById(orderId).orElseThrow(OrderDetailService::notFound));
    }

    /** Xử lý thông báo có tiền vào. SePay gửi lại nhiều lần khi lỗi mạng nên mỗi giao dịch chỉ ghi nhận một lần. */
    public void receiveWebhook(String body, String signature, String timestamp) {
        if (!isSignatureValid(body, signature, timestamp)) {
            writeError("Sai chữ ký", null, null, null);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Chữ ký không hợp lệ");
        }
        RequestSepayWebhook form = readBody(body);
        if (!"in".equals(form.transferType())) {
            return;
        }
        String accountNumber = properties.sepay().accountNumber();
        if (!accountNumber.isBlank() && !accountNumber.equals(form.accountNumber())) {
            writeError("Tiền vào tài khoản khác", null, form, null);
            return;
        }
        Matcher matcher = ORDER_CODE.matcher(form.content() == null ? "" : form.content().toUpperCase(Locale.ROOT));
        Long orderId = matcher.find()
                ? paymentRepository.findOrderIdByTransferContent(matcher.group()).orElse(null)
                : null;
        if (orderId == null) {
            writeError("Không tìm thấy đơn hàng", null, form, null);
            return;
        }
        transaction.executeWithoutResult(status -> receive(orderId, form));
    }

    private ResponsePaymentQr getQr(Order order) {
        Payment payment = orderMoneyService.findPrepayment(paymentRepository.findByOrderIdOrderById(order.getId()))
                .filter(item -> item.getStatus() == PaymentStatus.PENDING)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Đơn này không có khoản nào chờ chuyển khoản"));
        AppProperties.Sepay account = properties.sepay();
        String imageUrl = UriComponentsBuilder.fromUriString("https://vietqr.app/img")
                .queryParam("acc", "{acc}").queryParam("bank", "{bank}").queryParam("amount", "{amount}")
                .queryParam("des", "{des}").queryParam("template", "compact").queryParam("showinfo", "true")
                .queryParam("holder", "{holder}")
                .encode()
                .buildAndExpand(account.accountNumber(), account.bank(), transferAmount(payment).toPlainString(),
                        payment.getTransferContent(), account.accountName())
                .toUriString();
        return new ResponsePaymentQr(order.getOrderCode(), payment.getAmount(), transferAmount(payment),
                payment.getTransferContent(), imageUrl, payment.getExpiresAt());
    }

    // Khi demo, mọi đơn đều chuyển một số tiền nhỏ như nhau
    private BigDecimal transferAmount(Payment payment) {
        BigDecimal demoAmount = properties.sepay().demoAmount();
        return demoAmount == null || demoAmount.signum() <= 0 ? payment.getAmount() : demoAmount;
    }

    private void receive(Long orderId, RequestSepayWebhook form) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
        String bankTxnId = String.valueOf(form.id());
        if (paymentRepository.existsByBankTxnId(bankTxnId)) {
            return;
        }
        Payment payment = findPrepayment(orderId);
        if (payment.getStatus() == PaymentStatus.PAID) {
            writeError("Đơn đã được trả tiền trước đó", orderId, form, payment.getAmount());
            return;
        }
        BigDecimal expectedAmount = transferAmount(payment);
        if (form.transferAmount().compareTo(expectedAmount) < 0) {
            writeError("Chuyển thiếu tiền", orderId, form, expectedAmount);
            return;
        }
        if (form.transferAmount().compareTo(expectedAmount) > 0) {
            writeError("Chuyển thừa tiền", orderId, form, expectedAmount);
        }

        boolean onTime = order.getStatus() == OrderStatus.PENDING_PAYMENT;
        boolean accepted = onTime || (order.getStatus() == OrderStatus.EXPIRED && restore(order));
        // Khôi phục đơn làm entity đã đọc hết hiệu lực, nên đọc lại
        order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
        payment = findPrepayment(orderId);
        payment.setStatus(PaymentStatus.PAID);
        payment.setBankTxnId(bankTxnId);
        payment.setPaidAt(LocalDateTime.now());
        if (!accepted) {
            writeError("Tiền đến sau khi đơn đã đóng, cần hoàn lại cho khách", orderId, form, expectedAmount);
            return;
        }
        order.setStatus(OrderStatus.DEPOSITED);
        eventLogService.writePurchase(order);
        events.publishEvent(OrderChanged.of(order));
    }

    /** Tiền đến trễ: giữ lại hàng, voucher và chỗ lắp như lúc đặt. Trả về false nếu có thứ không còn. */
    private boolean restore(Order order) {
        Long orderId = order.getId();
        LocalDate installDate = order.getEstimatedArrivalAt().toLocalDate();
        Integer voucherId = order.getVoucher() == null ? null : order.getVoucher().getId();
        boolean voucherReused = voucherId != null
                && orderRepository.hasUsedVoucher(order.getCustomer().getId(), voucherId);
        Map<Long, Integer> quantities = orderStockService.countProducts(order);

        // Tiền đến trễ quá thì xe không còn kịp tới vào ngày đã chọn
        LocalDate earliestDate = shippingService.earliestInstallDate(LocalDate.now(),
                routeClient.findRoute(order.getLat(), order.getLng()));
        if (installDate.isBefore(earliestDate)) {
            return false;
        }

        if (voucherReused || !orderStockService.takeProducts(quantities)) {
            return false;
        }
        if (voucherId != null && !orderStockService.takeVoucher(voucherId)) {
            orderStockService.giveBackProducts(quantities);
            return false;
        }
        if (installSlotService.hold(orderRepository.getReferenceById(orderId), installDate).isEmpty()) {
            orderStockService.giveBackProducts(quantities);
            if (voucherId != null) {
                orderStockService.giveBackVoucher(voucherId);
            }
            return false;
        }
        // Khoản trả khi nhận hàng cũng đã hết hạn theo đơn, mở lại để thu sau
        paymentRepository.findByOrderIdOrderById(orderId).forEach(item -> item.setStatus(PaymentStatus.PENDING));
        return true;
    }

    private Payment findPrepayment(Long orderId) {
        List<Payment> payments = paymentRepository.findByOrderIdOrderById(orderId);
        return orderMoneyService.findPrepayment(payments).orElseThrow();
    }

    // SePay ký chuỗi "thời điểm gửi.nội dung" bằng khóa bí mật, hệ thống ký lại rồi so hai chữ ký
    private boolean isSignatureValid(String body, String signature, String timestamp) {
        String secret = properties.sepay().webhookSecret();
        if (secret.isBlank() || signature == null || timestamp == null || !timestamp.matches("[0-9]{1,12}")) {
            return false;
        }
        long difference = Math.abs(Instant.now().getEpochSecond() - Long.parseLong(timestamp));
        if (difference > MAX_TIME_DIFFERENCE_SECONDS) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal((timestamp + "." + body).getBytes(StandardCharsets.UTF_8));
            String expected = "sha256=" + HexFormat.of().formatHex(hash);
            // So sánh với thời gian cố định để không lộ phần đúng của chữ ký
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private RequestSepayWebhook readBody(String body) {
        try {
            RequestSepayWebhook form = objectMapper.readValue(body, RequestSepayWebhook.class);
            if (form.id() != null && form.transferType() != null && form.transferAmount() != null) {
                return form;
            }
        } catch (JacksonException exception) {
            // Báo lỗi chung ở dưới
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Nội dung thông báo không hợp lệ");
    }

    private void writeError(String reason, Long orderId, RequestSepayWebhook form, BigDecimal expectedAmount) {
        Map<String, Object> detail = new HashMap<>();
        detail.put("reason", reason);
        if (form != null) {
            detail.put("bankTxnId", form.id());
            detail.put("amount", form.transferAmount());
            detail.put("content", form.content());
        }
        if (expectedAmount != null) {
            detail.put("expectedAmount", expectedAmount);
        }
        auditLogService.write(AuditAction.PAYMENT_ERROR, null, orderId == null ? null : AuditLogService.ORDER,
                orderId, detail);
    }
}
