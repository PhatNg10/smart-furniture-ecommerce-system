package com.smartfurniture.controller;

import com.smartfurniture.service.ChatService;
import com.smartfurniture.service.SaleEmailService;
import jakarta.mail.Address;
import jakarta.mail.SendFailedException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.messaging.converter.SimpleMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test chat qua WebSocket thật, email, quên mật khẩu, chiến dịch, báo cáo và giám sát. */
class ChatAndReportApiTest extends ApiTest {

    @LocalServerPort
    int port;

    @Autowired
    ChatService chatService;

    @Autowired
    SaleEmailService saleEmailService;

    // Không gửi email thật
    @MockitoBean
    JavaMailSender mailSender;

    @BeforeEach
    void prepareMail() {
        when(mailSender.createMimeMessage()).thenAnswer(call -> new MimeMessage((Session) null));
    }

    @Test
    @DisplayName("Chat: yêu cầu đến nhân viên, từ chối thì chuyển người khác, nhận rồi nhắn hai chiều, đóng")
    void chat() throws Exception {
        String question = "{\"question\": \"Còn hàng không?\"}";
        BlockingQueue<String> customerEvents = connect(customer);
        post("/api/customer/chat", customer, question).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("MISSED"));
        assertTrue(next(customerEvents).contains("MISSED"));

        insertStaff("nhanvien2", "STAFF");
        Cookie staff2 = login("/api/auth/login", "nhanvien2");
        BlockingQueue<String> events = connect(staff);
        BlockingQueue<String> events2 = connect(staff2);
        post("/api/staff/chat/online", staff, null).andExpect(status().isNoContent());
        post("/api/staff/chat/online", staff2, null);

        long session = id(post("/api/customer/chat", customer, question).andExpect(jsonPath("$.status").value("WAITING")));
        post("/api/customer/chat", customer, question).andExpect(status().isConflict());
        assertTrue(next(events).contains("Còn hàng không?"));
        String path = "/api/staff/chat/" + session;
        post(path + "/accept", staff2, null).andExpect(status().isConflict());
        post(path + "/decline", staff, null).andExpect(status().isNoContent());
        assertTrue(next(events2).contains("REQUEST"));
        read("/api/staff/chat", staff2).andExpect(jsonPath("$.request.sessionId").value(session));
        post(path + "/accept", staff2, null).andExpect(status().isOk());
        assertTrue(next(customerEvents).contains("ACCEPTED"));
        assertTrue(next(events2).contains("ACCEPTED"));

        post(path + "/messages", staff2, "{\"content\": \"Dạ còn\"}").andExpect(status().isCreated());
        assertTrue(next(customerEvents).contains("Dạ còn"));
        post("/api/customer/chat/" + session + "/messages", customer, "{\"content\": \"Cảm ơn\"}");
        read(path + "/messages", staff2).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].content").value("Cảm ơn"));
        read(path + "/messages", staff).andExpect(status().isNotFound());
        insertCustomer("nguoila", null, null);
        read("/api/customer/chat/" + session + "/messages", login("/api/auth/login", "nguoila"))
                .andExpect(status().isNotFound());

        post("/api/customer/chat/" + session + "/close", customer, null).andExpect(status().isNoContent());
        read("/api/customer/chat/current", customer).andExpect(status().isNoContent());
        post(path + "/messages", staff2, "{\"content\": \"a\"}").andExpect(status().isConflict());

        // Kết thúc rồi vẫn xem lại được: khách thấy cả câu hỏi bị lỡ lúc đầu, nhân viên chỉ thấy cuộc mình tiếp
        read("/api/customer/chat/messages", customer).andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[3].content").value("Cảm ơn"));
        read("/api/staff/chat/history", staff2).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("CLOSED"));
        read("/api/staff/chat/history", staff).andExpect(jsonPath("$.totalElements").value(0));
        String today = LocalDate.now().toString();
        String chats = "/api/admin/chats";
        long staffId = jdbc.queryForObject("select id from staff where username = 'nhanvien2'", Long.class);
        read(chats + "?customer=khach&staffId=" + staffId + "&fromDate=" + today + "&toDate=" + today, admin)
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(session));
        read(chats + "?customer=nguoila", admin).andExpect(jsonPath("$.totalElements").value(0));
        read(chats + "?staffId=" + (staffId + 1), admin).andExpect(jsonPath("$.totalElements").value(0));
        read(chats + "?toDate=" + LocalDate.now().minusDays(1), admin).andExpect(jsonPath("$.totalElements").value(0));
        read(chats + "/" + session + "/messages", admin).andExpect(jsonPath("$.length()").value(3));
        read(chats, staff2).andExpect(status().isForbidden());
        read("/api/staff/chat", admin).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Chờ quá 2 phút thì báo không có người nhận; nhân viên đóng trang thì tự ngừng trực")
    void chatMissedAndDisconnect() throws Exception {
        StompSession connection = open(staff, new LinkedBlockingQueue<>());
        post("/api/staff/chat/online", staff, null);
        long session = id(post("/api/customer/chat", customer, "{\"question\": \"Hỏi\"}"));
        jdbc.update("update chat_session set created_at = ? where id = ?", LocalDateTime.now().minusMinutes(3), session);
        chatService.dispatch();
        // Yêu cầu còn nằm ở nhân viên thì chưa bị hủy
        read("/api/customer/chat/current", customer).andExpect(jsonPath("$.status").value("WAITING"));
        connection.disconnect();
        for (int i = 0; i < 50 && ChatAndReportApiTest.<Boolean>json(read("/api/staff/chat", staff), "$.online"); i++) {
            Thread.sleep(100);
        }
        read("/api/staff/chat", staff).andExpect(jsonPath("$.online").value(false));
        assertEquals("MISSED", jdbc.queryForObject("select status from chat_session", String.class));
    }

    @Test
    @DisplayName("WebSocket từ chối người chưa đăng nhập, website lạ và việc nghe trộm người khác")
    void webSocketSecurity() throws Exception {
        assertThrows(ExecutionException.class, () -> open(null, new LinkedBlockingQueue<>()));
        assertThrows(ExecutionException.class,
                () -> open(customer, "https://trang-la.vn", new LinkedBlockingQueue<>()));
        BlockingQueue<String> stolen = new LinkedBlockingQueue<>();
        StompSession session = open(customer, new LinkedBlockingQueue<>());
        session.subscribe("/queue/chat", handler(stolen));
        assertNull(stolen.poll(500, TimeUnit.MILLISECONDS));
        for (int i = 0; i < 30 && session.isConnected(); i++) {
            Thread.sleep(100);
        }
        assertTrue(!session.isConnected());
    }

    @Test
    @DisplayName("Quên mật khẩu: nhận mã qua email, sai 5 lần thì hủy mã, đổi xong thì đăng xuất mọi nơi")
    void resetPassword() throws Exception {
        var response = post("/api/auth/forgot-password", null, "{\"email\": \"khach@gmail.com\"}")
                .andExpect(status().isNoContent());
        Cookie anonymous = response.andReturn().getResponse().getCookie("SESSION");
        post("/api/auth/forgot-password", null, "{\"email\": \"khach@gmail.com\"}")
                .andExpect(status().isTooManyRequests());
        ArgumentCaptor<MimeMessage> mail = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, timeout(5000)).send(mail.capture());
        Matcher code = Pattern.compile(">([0-9]{6})<").matcher(findText(mail.getValue()));
        assertTrue(code.find());

        String form = "{\"code\": \"%s\", \"newPassword\": \"matkhaumoi1\"}";
        String wrong = code.group(1).equals("000000") ? "111111" : "000000";
        post("/api/auth/reset-password", anonymous, form.formatted(wrong)).andExpect(status().isBadRequest());
        post("/api/auth/reset-password", null, form.formatted(code.group(1))).andExpect(status().isBadRequest());
        post("/api/auth/reset-password", anonymous, form.formatted(code.group(1))).andExpect(status().isNoContent());
        read("/api/auth/me", customer).andExpect(status().isUnauthorized());
        post("/api/auth/login", null, "{\"login\": \"khach\", \"password\": \"matkhaumoi1\"}")
                .andExpect(status().isOk());
        post("/api/auth/reset-password", anonymous, form.formatted(code.group(1))).andExpect(status().isBadRequest());

        // Email không có tài khoản: trả lời như bình thường, không gửi gì, sai 5 lần thì mã bị hủy
        Cookie other = post("/api/auth/forgot-password", null, "{\"email\": \"khongco@gmail.com\"}")
                .andExpect(status().isNoContent()).andReturn().getResponse().getCookie("SESSION");
        for (int i = 0; i < 5; i++) {
            post("/api/auth/reset-password", other, form.formatted("123456"))
                    .andExpect(jsonPath("$.message").value("Mã không đúng"));
        }
        post("/api/auth/reset-password", other, form.formatted("123456"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Mã đã hết hiệu lực")));
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("Email giảm giá gửi một lần cho mỗi đợt, chỉ gửi khách đồng ý nhận")
    void saleEmail() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        send(HttpMethod.PUT, "/api/customer/wishlist/" + sofa, customer, null);
        insertCustomer("khongnhan", null, null);
        jdbc.update("update customer set email_opt_in = false where username = 'khongnhan'");
        send(HttpMethod.PUT, "/api/customer/wishlist/" + sofa, login("/api/auth/login", "khongnhan"), null);
        saleEmailService.sendAll();
        verify(mailSender, times(0)).send(any(MimeMessage.class));
        jdbc.update("insert into sale_product (product_id, discount_percent, start_at, end_at) values (?, 20, ?, ?)",
                sofa, LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));
        saleEmailService.sendAll();
        saleEmailService.sendAll();
        ArgumentCaptor<MimeMessage> mail = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(mail.capture());
        assertEquals("khach@gmail.com", mail.getValue().getAllRecipients()[0].toString());
        assertTrue(findText(mail.getValue()).contains("800.000 đ"));
    }

    @Test
    @DisplayName("Email giảm giá: bỏ qua tài khoản mẫu và địa chỉ sai, máy chủ lỗi thì lần sau gửi lại")
    void saleEmailFailed() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        send(HttpMethod.PUT, "/api/customer/wishlist/" + sofa, customer, null);
        jdbc.update("insert into sale_product (product_id, discount_percent, start_at, end_at) values (?, 20, ?, ?)",
                sofa, LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(1));
        String countNotified = "select count(*) from wishlist where notified_at is not null";

        doThrow(new MailAuthenticationException("sai mật khẩu")).when(mailSender).send(any(MimeMessage.class));
        saleEmailService.sendAll();
        assertEquals(0, jdbc.queryForObject(countNotified, Integer.class));

        Address[] wrong = {new InternetAddress("khach@gmail.com")};
        doThrow(new MailSendException(Map.of("email", new SendFailedException("không có địa chỉ này", null,
                new Address[0], new Address[0], wrong)))).when(mailSender).send(any(MimeMessage.class));
        saleEmailService.sendAll();
        saleEmailService.sendAll();
        assertEquals(1, jdbc.queryForObject(countNotified, Integer.class));
        verify(mailSender, times(2)).send(any(MimeMessage.class));

        jdbc.update("update wishlist set notified_at = null");
        jdbc.update("update customer set email = 'khach@example.com' where username = 'khach'");
        saleEmailService.sendAll();
        assertEquals(1, jdbc.queryForObject(countNotified, Integer.class));
        verify(mailSender, times(2)).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("Chiến dịch, ghi hành vi, báo cáo và cảnh báo")
    void campaignAndReport() throws Exception {
        String campaign = """
                {"name": "Hè", "channel": "FACEBOOK", "utmCampaign": "he-2026", "startDate": "2026-06-01",
                 "endDate": "2026-08-01", "budget": 1000000}
                """;
        post("/api/admin/campaigns", admin, campaign).andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingUrl").value(
                        org.hamcrest.Matchers.endsWith("/?utm_source=facebook&utm_campaign=he-2026")));
        post("/api/admin/campaigns", admin, campaign).andExpect(status().isConflict());

        String event = """
                {"sessionId": "%s", "eventName": "%s", "pageUrl": "/%s", "utmSource": "facebook", "utmCampaign": "he-2026"}
                """;
        for (int i = 0; i < 20; i++) {
            post("/api/events", null, event.formatted("s" + i, "PAGE_VIEW", "a".repeat(400)))
                    .andExpect(status().isNoContent());
        }
        post("/api/events", null, event.formatted("s", "PURCHASE", "")).andExpect(status().isBadRequest());
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        post("/api/events", customer, event.formatted("s1", "ADD_TO_CART", ""));
        addToCart(customer, sofa, 2);
        long order = id(post("/api/customer/orders", customer, orderForm("COD", null)));
        for (String next : new String[]{"CONFIRMED", "DELIVERING", "COMPLETED"}) {
            send(HttpMethod.PATCH, "/api/staff/orders/" + order + "/status", staff,
                    "{\"status\": \"" + next + "\", \"collectedBy\": \"CASH\"}").andExpect(status().isOk());
        }
        for (int i = 0; i < 5; i++) {
            post("/api/auth/login", null, "{\"login\": \"khach\", \"password\": \"sai\"}");
        }

        String range = "?fromDate=" + LocalDate.now().minusDays(6) + "&toDate=" + LocalDate.now();
        String reports = "/api/admin/reports/";
        read(reports + "revenue" + range + "&channel=FACEBOOK&productType=SOFA", admin)
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].revenue").value(0))
                .andExpect(jsonPath("$[6].revenue").value(2_000_000));
        read(reports + "revenue" + range + "&channel=PINTEREST", admin).andExpect(jsonPath("$[6].orderCount").value(0));
        read(reports + "campaigns" + range, admin).andExpect(jsonPath("$[0].visitCount").value(20))
                .andExpect(jsonPath("$[0].orderCount").value(1))
                .andExpect(jsonPath("$[0].revenue").value(2_000_000));
        for (String name : new String[]{"funnel", "consulted-items", "average-order-value", "customer-locations"}) {
            read(reports + name + range, admin).andExpect(status().isOk());
        }
        read(reports + "revenue?fromDate=2020-01-01&toDate=2024-12-31", admin).andExpect(status().isOk());
        read(reports + "revenue?fromDate=2020-01-01&toDate=2025-02-01", admin).andExpect(status().isBadRequest());
        read(reports + "campaigns" + range + "&productType=BED", admin).andExpect(jsonPath("$[0].orderCount").value(0));
        int campaignId = jdbc.queryForObject("select id from campaign", Integer.class);
        read(reports + "orders" + range + "&channel=FACEBOOK&productType=SOFA&campaignId=" + campaignId, admin)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(order))
                .andExpect(jsonPath("$.content[0].completedAt").exists());
        for (String filter : new String[]{"&channel=EMAIL", "&productType=BED", "&campaignId=0", "&apartmentType=STUDIO"}) {
            read(reports + "orders" + range + filter, admin).andExpect(jsonPath("$.totalElements").value(0));
        }
        // Một lượt truy cập có mua trong 20 lượt đến từ Facebook, thêm một lượt khách tự vào
        post("/api/events", null, "{\"sessionId\": \"x\", \"eventName\": \"PAGE_VIEW\", \"pageUrl\": \"http://shop/a\", "
                + "\"referrer\": \"http://shop/b\"}").andExpect(status().isNoContent());
        read(reports + "traffic" + range, admin).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].source").value("DIRECT"))
                .andExpect(jsonPath("$[1].source").value("FACEBOOK"))
                .andExpect(jsonPath("$[1].visitCount").value(20)).andExpect(jsonPath("$[1].cartCount").value(1))
                .andExpect(jsonPath("$[1].purchaseCount").value(1)).andExpect(jsonPath("$[1].orderCount").value(1))
                .andExpect(jsonPath("$[1].revenue").value(2_000_000));
        read(reports + "traffic" + range + "&channel=EMAIL", admin).andExpect(jsonPath("$.length()").value(0));
        read("/api/admin/payment-results?days=7", admin).andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[6].errorCount").value(0));
        read(reports + "traffic" + range, staff).andExpect(status().isForbidden());
        read(reports + "orders" + range, staff).andExpect(status().isForbidden());
        read(reports + "revenue", admin).andExpect(status().isBadRequest());
        read(reports + "revenue" + range, staff).andExpect(status().isForbidden());

        read("/api/admin/alerts", admin).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("ABNORMAL_LOGIN"))
                .andExpect(jsonPath("$[1].type").value("ABNORMAL_CLICK"));
        read("/api/admin/audit-logs" + range + "&action=UPDATE_ORDER_STATUS", admin)
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].actor").value("nhanvien"))
                .andExpect(jsonPath("$.content[0].detail.status").value("COMPLETED"));
    }

    private String findText(MimeMessage message) throws Exception {
        return message.getContent().toString();
    }

    private BlockingQueue<String> connect(Cookie cookie) throws Exception {
        BlockingQueue<String> events = new LinkedBlockingQueue<>();
        open(cookie, events);
        // Chờ server ghi nhận đăng ký nghe trước khi có thông báo đầu tiên
        Thread.sleep(300);
        return events;
    }

    private StompSession open(Cookie cookie, BlockingQueue<String> events) throws Exception {
        return open(cookie, "http://localhost:8080", events);
    }

    private StompSession open(Cookie cookie, String origin, BlockingQueue<String> events) throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new SimpleMessageConverter());
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.setOrigin(origin);
        if (cookie != null) {
            headers.add("Cookie", "SESSION=" + cookie.getValue());
        }
        StompSession session = client.connectAsync("ws://localhost:" + port + "/ws", headers,
                new StompSessionHandlerAdapter() {
                }).get(5, TimeUnit.SECONDS);
        session.subscribe("/user/queue/chat", handler(events));
        return session;
    }

    private StompFrameHandler handler(BlockingQueue<String> events) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                events.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        };
    }

    private String next(BlockingQueue<String> events) throws InterruptedException {
        String event = events.poll(5, TimeUnit.SECONDS);
        assertNotNull(event, "Không nhận được thông báo");
        return event;
    }
}
