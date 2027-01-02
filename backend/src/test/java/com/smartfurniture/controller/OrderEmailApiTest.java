package com.smartfurniture.controller;

import com.smartfurniture.service.OrderEmailService;
import com.smartfurniture.service.VoucherEmailService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test email về đơn hàng, hoàn trả, nhắc ngày giao và voucher. Không gửi email thật. */
class OrderEmailApiTest extends ApiTest {

    @Autowired
    OrderEmailService orderEmailService;

    @Autowired
    VoucherEmailService voucherEmailService;

    @MockitoBean
    JavaMailSender mailSender;

    @BeforeEach
    void prepareMail() {
        when(mailSender.createMimeMessage()).thenAnswer(call -> new MimeMessage((Session) null));
    }

    @Test
    @DisplayName("Đơn hàng: gửi email khi đặt xong, đang giao, hoàn tất, từ chối và chấp nhận hoàn trả")
    void orderEmails() throws Exception {
        long order = createOrder("COD");
        String placed = lastMail(1, "Đặt hàng thành công");
        assertTrue(placed.contains("Đèn &lt;b&gt;"));
        assertTrue(placed.contains("/orders.html?id=" + order));
        assertTrue(placed.contains("/invoices/"));
        assertTrue(placed.contains("Số tiền trả khi nhận hàng"));

        move(order, "CONFIRMED", "null");
        move(order, "DELIVERING", "null");
        lastMail(2, "Đơn hàng đang được giao");
        move(order, "COMPLETED", "\"CASH\"");
        lastMail(3, "Đơn hàng đã hoàn tất");

        String returnPath = "/api/customer/orders/" + order + "/returns?reason=DAMAGED";
        long first = id(upload(returnPath, customer, image("files")));
        post("/api/staff/returns/" + first + "/reject", staff, "{\"rejectReason\": \"Hàng còn tốt\"}").andExpect(status().isOk());
        assertTrue(lastMail(4, "Yêu cầu hoàn trả không được chấp nhận").contains("Hàng còn tốt"));
        long second = id(upload(returnPath, customer, image("files")));
        post("/api/staff/returns/" + second + "/approve", staff, null).andExpect(status().isOk());
        assertTrue(lastMail(5, "Yêu cầu hoàn trả đã được chấp nhận").contains("Cửa hàng sẽ hoàn"));
    }

    @Test
    @DisplayName("Đơn chưa chuyển khoản thì chưa gửi email, hủy thì có")
    void cancelEmail() throws Exception {
        long order = createOrder("QR");
        verify(mailSender, after(500).times(0)).send(any(MimeMessage.class));
        post("/api/customer/orders/" + order + "/cancel", customer, "{\"reason\": \"CHANGED_MIND\"}")
                .andExpect(status().isOk());
        String text = lastMail(1, "Đơn hàng đã được hủy");
        assertTrue(text.contains("Đổi ý"));
        assertTrue(!text.contains("Cửa hàng sẽ hoàn"));
    }

    @Test
    @DisplayName("Nhắc ngày giao một lần, trước một ngày; máy chủ email lỗi thì lần sau gửi lại")
    void installReminder() throws Exception {
        long order = createOrder("COD");
        lastMail(1, "Đặt hàng thành công");
        orderEmailService.sendInstallReminders();
        verify(mailSender, times(1)).send(any(MimeMessage.class));

        jdbc.update("update install_slot set order_id = null where order_id = ?", order);
        jdbc.update("delete from install_slot where work_date = ?", LocalDate.now().plusDays(1));
        jdbc.update("insert into install_slot (work_date, team_id, order_id) values (?, 1, ?)",
                LocalDate.now().plusDays(1), order);
        doThrow(new MailAuthenticationException("sai mật khẩu")).when(mailSender).send(any(MimeMessage.class));
        orderEmailService.sendInstallReminders();
        doNothing().when(mailSender).send(any(MimeMessage.class));
        orderEmailService.sendInstallReminders();
        orderEmailService.sendInstallReminders();
        lastMail(3, "Ngày mai giao và lắp đặt");
    }

    @Test
    @DisplayName("Voucher: báo trước một ngày, mỗi khách một lần, chỉ khách đồng ý nhận email")
    void voucherEmail() throws Exception {
        insertCustomer("khongnhan", null, null);
        jdbc.update("update customer set email_opt_in = false where username = 'khongnhan'");
        long policy = id(post("/api/admin/voucher-policies", admin,
                "{\"name\": \"Chính sách\", \"minOrderValue\": 2000000, \"maxDiscountAmount\": null, \"productType\": \"SOFA\"}"));
        createVoucher("XAQUA", policy, LocalDateTime.now().plusHours(30));
        createVoucher("DANGCHAY", policy, LocalDateTime.now().minusHours(1));
        voucherEmailService.sendAll();
        verify(mailSender, times(0)).send(any(MimeMessage.class));

        long id = createVoucher("SAPTOI", policy, LocalDateTime.now().plusHours(20));
        send(HttpMethod.PATCH, "/api/admin/vouchers/" + id + "/active", admin, "{\"active\": false}");
        voucherEmailService.sendAll();
        verify(mailSender, times(0)).send(any(MimeMessage.class));
        send(HttpMethod.PATCH, "/api/admin/vouchers/" + id + "/active", admin, "{\"active\": true}");
        voucherEmailService.sendAll();
        voucherEmailService.sendAll();
        String text = lastMail(1, "Voucher SAPTOI giảm 15% sắp bắt đầu");
        assertTrue(text.contains("2.000.000 đ"));
        assertTrue(text.contains("Sofa"));
    }

    // Chờ đủ số email đã gửi, kiểm tra người nhận và tiêu đề của email cuối, trả về nội dung
    private String lastMail(int count, String subject) throws Exception {
        ArgumentCaptor<MimeMessage> mails = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, timeout(5000).times(count)).send(mails.capture());
        List<MimeMessage> sent = mails.getAllValues();
        MimeMessage last = sent.getLast();
        assertTrue(last.getSubject().startsWith(subject), last.getSubject());
        assertEquals("khach@gmail.com", last.getAllRecipients()[0].toString());
        return last.getContent().toString();
    }

    private long createOrder(String method) throws Exception {
        long lamp = createProduct("Đèn <b>", "LAMP", 500_000, 5, false);
        addToCart(customer, lamp, 2);
        return id(post("/api/customer/orders", customer, orderForm(method, null)).andExpect(status().isCreated()));
    }

    private void move(long order, String status, String collectedBy) throws Exception {
        send(HttpMethod.PATCH, "/api/staff/orders/" + order + "/status", staff,
                "{\"status\": \"" + status + "\", \"collectedBy\": " + collectedBy + "}").andExpect(status().isOk());
    }

    private long createVoucher(String code, long policy, LocalDateTime startAt) throws Exception {
        LocalDateTime start = startAt.withNano(0);
        return id(post("/api/admin/vouchers", admin, """
                {"code": "%s", "policyId": %d, "discountPercent": 15, "startAt": "%s", "endAt": "%s", "usageLimit": 50}
                """.formatted(code, policy, start, start.plusDays(3))).andExpect(status().isCreated()));
    }
}
