package com.smartfurniture.controller;

import com.smartfurniture.service.OrderExpiryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test đặt hàng, thanh toán, xử lý đơn, hủy, hoàn trả, đánh giá và hóa đơn. */
class OrderApiTest extends ApiTest {

    @Autowired
    OrderExpiryService orderExpiryService;

    @Test
    @DisplayName("Đơn COD: cọc 10%, nhận tiền cọc, giao xong thu phần còn lại, đánh giá, hoàn trả, hoàn tiền")
    void codOrderFromStartToReturn() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 10_000_000, 5, true);
        long lamp = createProduct("Đèn", "LAMP", 500_000, 5, false);
        addToCart(customer, sofa, 2);
        addToCart(customer, lamp, 1);
        post("/api/events", customer, """
                {"sessionId": "s1", "eventName": "PRODUCT_VIEW", "pageUrl": "/", "productId": %d,
                 "utmSource": "facebook", "utmCampaign": "he-2026"}
                """.formatted(sofa)).andExpect(status().isNoContent());

        ResultActions created = post("/api/customer/orders", customer, orderForm("COD", null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.shippingFee").value(180_000))
                .andExpect(jsonPath("$.totalAmount").value(20_680_000))
                .andExpect(jsonPath("$.receiverName").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$.address").value(org.hamcrest.Matchers.startsWith("12 Lê Lợi, Phường Ba Đình")))
                .andExpect(jsonPath("$.invoiceAvailable").value(false));
        long order = id(created);
        String code = json(created, "$.orderCode");
        assertEquals(3, stock(sofa));
        read("/api/customer/cart", customer).andExpect(jsonPath("$.items.length()").value(0));
        read("/api/customer/orders/" + order + "/payment-qr", customer)
                .andExpect(jsonPath("$.amount").value(2_000_000))
                .andExpect(jsonPath("$.transferContent").value(code))
                .andExpect(jsonPath("$.qrImageUrl").value(org.hamcrest.Matchers.containsString("CUA%20HANG")));
        read("/api/customer/orders/" + order + "/invoice", customer).andExpect(status().isConflict());

        pay(1, "MBVCB.123." + code + ".CT tu 01", 2_000_000).andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        // SePay gửi lại đúng thông báo cũ thì không ghi nhận thêm
        pay(1, code, 2_000_000).andExpect(status().isOk());
        assertEquals("DEPOSITED", orderStatus(order));
        assertEquals(1, count("select count(*) from event_log where event_name = 'PURCHASE' and utm_campaign = 'he-2026'"));
        assertEquals(0, count("select count(*) from audit_log where action = 'PAYMENT_ERROR'"));

        read("/api/customer/orders/" + order + "/invoice", customer).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        String verifyCode = jdbc.queryForObject("select verify_code from orders where id = ?", String.class, order);
        read("/api/invoices/" + verifyCode, null).andExpect(jsonPath("$.totalAmount").value(20_680_000));
        read("/api/invoices/sai", null).andExpect(status().isNotFound());

        // Không được nhảy bước
        move(order, "COMPLETED", "CASH").andExpect(status().isConflict());
        move(order, "CONFIRMED", null).andExpect(status().isOk());
        move(order, "DELIVERING", null).andExpect(status().isOk());
        move(order, "COMPLETED", null).andExpect(status().isBadRequest());
        String review = "{\"positive\": true, \"comment\": \"Đẹp\"}";
        String reviewPath = "/api/customer/products/" + sofa + "/review";
        send(HttpMethod.PUT, reviewPath, customer, review).andExpect(status().isForbidden());
        move(order, "COMPLETED", "BANK_TRANSFER").andExpect(status().isOk())
                .andExpect(jsonPath("$.order.remainingAmount").value(0))
                .andExpect(jsonPath("$.refundDue").value(0));

        send(HttpMethod.PUT, reviewPath, customer, review).andExpect(status().isOk());
        send(HttpMethod.PUT, reviewPath, customer, "{\"positive\": false}").andExpect(status().isOk());
        read("/api/products/sofa", null).andExpect(jsonPath("$.reviewSummary.negativeCount").value(1))
                .andExpect(jsonPath("$.reviewSummary.positiveCount").value(0));

        String returnPath = "/api/customer/orders/" + order + "/returns?reason=";
        upload(returnPath + "DAMAGED", customer).andExpect(status().isBadRequest());
        upload(returnPath + "OTHER", customer, image("files")).andExpect(status().isBadRequest());
        long returnId = id(upload(returnPath + "DAMAGED", customer, image("files"), video())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.refundAmount").value(20_500_000))
                .andExpect(jsonPath("$.media[1].type").value("VIDEO")));
        upload(returnPath + "DAMAGED", customer, image("files")).andExpect(status().isConflict());
        read("/api/staff/returns", staff).andExpect(jsonPath("$.totalElements").value(1));
        String orderCode = jdbc.queryForObject("select order_code from orders where id = ?", String.class, order);
        for (String keyword : new String[]{orderCode, "văn an", " "}) {
            mvc.perform(get("/api/staff/returns").param("keyword", keyword).cookie(staff))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.content[0].receiverName").value("Nguyễn Văn An"));
        }
        read("/api/staff/returns?keyword=khongco", staff).andExpect(jsonPath("$.totalElements").value(0));
        read("/api/staff/returns?status=APPROVED&keyword=" + orderCode, staff)
                .andExpect(jsonPath("$.totalElements").value(0));
        post("/api/staff/returns/" + returnId + "/approve", staff, null).andExpect(status().isOk());
        post("/api/staff/returns/" + returnId + "/approve", staff, null).andExpect(status().isConflict());
        read("/api/staff/orders?needsRefund=true", staff).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].refundDue").value(20_500_000));
        post("/api/staff/orders/" + order + "/refund", staff, "{\"method\": \"CASH\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.refundDue").value(0))
                .andExpect(jsonPath("$.payments[2].amount").value(20_500_000));
        post("/api/staff/orders/" + order + "/refund", staff, "{\"method\": \"CASH\"}").andExpect(status().isConflict());
        assertEquals(3, stock(sofa));
    }

    @Test
    @DisplayName("Đơn COD không có món cần cọc thì nhận ngay, đơn QR phải trả đủ trước")
    void prepaymentByMethod() throws Exception {
        long lamp = createProduct("Đèn", "LAMP", 500_000, 5, false);
        addToCart(customer, lamp, 1);
        post("/api/customer/orders", customer, orderForm("COD", null))
                .andExpect(jsonPath("$.status").value("DEPOSITED"))
                .andExpect(jsonPath("$.checkoutMethod").value("COD"))
                .andExpect(jsonPath("$.invoiceAvailable").value(true));
        addToCart(customer, lamp, 1);
        ResultActions qr = post("/api/customer/orders", customer, orderForm("QR", null))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.checkoutMethod").value("QR"));
        pay(5, json(qr, "$.orderCode"), 680_000);
        long order = id(qr);
        assertEquals("DEPOSITED", orderStatus(order));
        move(order, "CONFIRMED", null);
        move(order, "DELIVERING", null);
        move(order, "COMPLETED", null).andExpect(status().isOk());
        assertEquals(2, count("select count(*) from event_log where event_name = 'PURCHASE'"));
    }

    @Test
    @DisplayName("Voucher cộng dồn với giảm giá, chặn mức tối đa, mỗi khách một lần, hủy đơn thì dùng lại được")
    void voucher() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 10_000_000, 9, false);
        long lamp = createProduct("Đèn", "LAMP", 1_000_000, 9, false);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        jdbc.update("insert into sale_product (product_id, discount_percent, start_at, end_at) values (?, 20, ?, ?)",
                sofa, now.minusDays(1), now.plusDays(1));
        createVoucher("GIAM10", 10, 1_000_000, null, null, 5);
        createVoucher("SOFA50", 50, 0, 1_500_000L, "SOFA", 5);
        createVoucher("LONNHAT", 95, 0, null, null, 5);
        createVoucher("DONLON", 10, 900_000_000, null, null, 5);
        // Voucher cùng mã tạo sau nhưng đã hết hạn thì không được dùng thay cái còn hạn
        jdbc.update("""
                insert into voucher (code, policy_id, discount_percent, start_at, end_at, usage_limit, used_count, is_active)
                select code, policy_id, 50, ?, ?, 5, 0, true from voucher where code = 'GIAM10'
                """, now.minusDays(9), now.minusDays(1));

        addToCart(customer, sofa, 1);
        addToCart(customer, lamp, 1);
        preview("GIAM10").andExpect(jsonPath("$.items[0].lineTotal").value(8_000_000))
                .andExpect(jsonPath("$.items[0].discountPercent").value(20))
                .andExpect(jsonPath("$.items[1].lineTotal").value(1_000_000))
                .andExpect(jsonPath("$.itemsTotal").value(9_000_000))
                .andExpect(jsonPath("$.voucherDiscount").value(1_100_000))
                .andExpect(jsonPath("$.totalAmount").value(8_080_000));
        jdbc.update("delete from voucher where end_at < ?", now);
        preview("sofa50").andExpect(jsonPath("$.voucherDiscount").value(1_500_000));
        preview("LONNHAT").andExpect(jsonPath("$.voucherDiscount").value(8_450_000));
        preview("DONLON").andExpect(jsonPath("$.voucherError").exists())
                .andExpect(jsonPath("$.itemsTotal").value(9_000_000));
        preview("KHONGCO").andExpect(jsonPath("$.voucherError").exists());

        long order = id(post("/api/customer/orders", customer, orderForm("COD", "GIAM10"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.voucherCode").value("GIAM10"))
                .andExpect(jsonPath("$.items[0].lineTotal").value(8_000_000))
                .andExpect(jsonPath("$.itemsTotal").value(9_000_000))
                .andExpect(jsonPath("$.voucherDiscount").value(1_100_000))
                .andExpect(jsonPath("$.totalAmount").value(8_080_000)));
        // Doanh thu tính theo tiền khách thật sự trả
        assertEquals(7_900_000, count("select sum(line_total) from order_item"));
        read("/api/customer/orders/" + order + "/invoice", customer).andExpect(status().isOk());
        read("/api/invoices/" + json(read("/api/customer/orders/" + order, customer), "$.verifyCode"), null)
                .andExpect(jsonPath("$.voucherDiscount").value(1_100_000));
        assertEquals(1, count("select used_count from voucher where code = 'GIAM10'"));
        addToCart(customer, sofa, 1);
        post("/api/customer/orders", customer, orderForm("COD", "GIAM10")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.voucherCode").exists());

        cancel(order, "{}").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(0, count("select used_count from voucher where code = 'GIAM10'"));
        assertEquals(9, stock(sofa));
        post("/api/customer/orders", customer, orderForm("COD", "GIAM10")).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Đơn quá 15 phút thì hết hạn và trả lại hàng; tiền đến trễ thì khôi phục hoặc báo phải hoàn")
    void expireAndLatePayment() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 2, true);
        addToCart(customer, sofa, 2);
        ResultActions created = post("/api/customer/orders", customer, orderForm("QR", null));
        long order = id(created);
        String code = json(created, "$.orderCode");
        orderExpiryService.expireOverdueOrders();
        assertEquals("PENDING_PAYMENT", orderStatus(order));
        jdbc.update("update orders set created_at = ? where id = ?", LocalDateTime.now().minusMinutes(16), order);
        orderExpiryService.expireOverdueOrders();
        assertEquals("EXPIRED", orderStatus(order));
        assertEquals(2, stock(sofa));
        assertEquals(0, count("select count(*) from install_slot where order_id is not null"));

        pay(7, code, 2_180_000).andExpect(status().isOk());
        assertEquals("DEPOSITED", orderStatus(order));
        assertEquals(0, stock(sofa));
        assertEquals(1, count("select count(*) from install_slot where order_id is not null"));
        cancel(order, "{\"reason\": \"UNREACHABLE\"}").andExpect(status().isBadRequest());
        cancel(order, "{\"reason\": \"OTHER\"}").andExpect(status().isBadRequest());
        cancel(order, "{\"reason\": \"CHANGED_MIND\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.cancellation.reasonLabel").exists());
        cancel(order, "{}").andExpect(status().isConflict());
        read("/api/staff/orders/" + order, staff).andExpect(jsonPath("$.refundDue").value(2_180_000));

        read("/api/staff/orders?needsRefund=true", staff).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].refundDue").value(2_180_000))
                .andExpect(jsonPath("$.content[0].items[0].name").value("Sofa"));
        post("/api/staff/orders/" + order + "/refund", staff, "{\"method\": \"CASH\"}").andExpect(status().isOk());
        read("/api/staff/orders?needsRefund=true", staff).andExpect(jsonPath("$.totalElements").value(0));

        // Đơn khác hết hạn rồi hàng bị bán hết, tiền đến trễ thì phải hoàn lại
        addToCart(customer, sofa, 2);
        created = post("/api/customer/orders", customer, orderForm("COD", null));
        long second = id(created);
        jdbc.update("update orders set created_at = ? where id = ?", LocalDateTime.now().minusMinutes(16), second);
        orderExpiryService.expireOverdueOrders();
        post("/api/admin/products/" + sofa + "/stock", admin, "{\"change\": -1}");
        pay(8, json(created, "$.orderCode"), 200_000).andExpect(status().isOk());
        assertEquals("EXPIRED", orderStatus(second));
        assertEquals(1, stock(sofa));
        read("/api/staff/orders/" + second, staff).andExpect(jsonPath("$.refundDue").value(200_000));
        read("/api/admin/alerts", admin).andExpect(jsonPath("$[0].type").value("PAYMENT_ERROR"));
    }

    @Test
    @DisplayName("Thông báo SePay sai chữ ký, cũ, thiếu tiền hoặc không khớp đơn thì không ghi nhận tiền")
    void badWebhook() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 2, true);
        addToCart(customer, sofa, 1);
        ResultActions created = post("/api/customer/orders", customer, orderForm("QR", null));
        String code = json(created, "$.orderCode");
        String body = webhookBody(1, code, 1_180_000);
        long now = Instant.now().getEpochSecond();
        webhook(body, now, "sha256=" + "0".repeat(64)).andExpect(status().isUnauthorized());
        webhook(body, now - 1000, sign(body, now - 1000)).andExpect(status().isUnauthorized());
        webhook(body + " ", now, sign(body, now)).andExpect(status().isUnauthorized());
        webhook("{}", now, sign("{}", now)).andExpect(status().isBadRequest());
        pay(2, code, 1_000).andExpect(status().isOk());
        pay(3, "khong co ma don", 1_180_000).andExpect(status().isOk());
        assertEquals("PENDING_PAYMENT", orderStatus(id(created)));
        assertEquals(5, count("select count(*) from audit_log where action = 'PAYMENT_ERROR'"));
        pay(4, code.toLowerCase(), 1_180_000).andExpect(status().isOk());
        assertEquals("DEPOSITED", orderStatus(id(created)));
    }

    @Test
    @DisplayName("Nhiều khách đặt cùng lúc: không bán quá số hàng, không giao một đội cho hai đơn")
    void concurrentOrders() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 4, false);
        long pack = createPackage("Gói", 5_000_000, sofa, 1);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            insertCustomer("nguoi" + i, "Khách", "0901234567");
            var session = login("/api/auth/login", "nguoi" + i);
            if (i % 2 == 0) {
                addToCart(session, sofa, 1);
            } else {
                post("/api/customer/cart/items", session, "{\"packageId\": " + pack + ", \"quantity\": 1}");
            }
            tasks.add(() -> post("/api/customer/orders", session, orderForm("COD", null))
                    .andReturn().getResponse().getStatus());
        }
        // Một khách bấm đặt hàng hai lần
        tasks.add(tasks.getFirst());
        // Trong lúc đó quản trị viên sửa thông tin sản phẩm, không được làm sai số tồn kho
        String product = "/api/admin/products/" + sofa;
        String url = json(read(product, admin), "$.imageUrls[0]");
        for (int i = 0; i < 6; i++) {
            String form = """
                    {"name": "Sofa %d", "type": "SOFA", "price": 1000000, "lengthCm": 100, "widthCm": 50, "heightCm": 80,
                     "material": "Gỗ", "color": "Nâu", "description": "Mô tả", "imageUrls": ["%s"], "requiresDeposit": false}
                    """.formatted(i, url);
            tasks.add(() -> send(HttpMethod.PUT, product, admin, form).andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = run(tasks);
        assertEquals(4, statuses.stream().filter(value -> value == 201).count(), statuses.toString());
        assertTrue(statuses.stream().noneMatch(value -> value >= 500), statuses.toString());
        assertEquals(6, statuses.stream().filter(value -> value == 200).count(), statuses.toString());
        assertEquals(0, stock(sofa));
        assertEquals(4, count("select count(*) from install_slot where order_id is not null"));
        assertEquals(4, count("select count(*) from orders"));
    }

    @Test
    @DisplayName("Voucher còn một lượt, nhiều khách dùng cùng lúc thì chỉ một người được")
    void concurrentVoucherAndPayment() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 50, false);
        createVoucher("MOTLUOT", 10, 0, null, null, 1);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            insertCustomer("nguoi" + i, "Khách", "0901234567");
            var session = login("/api/auth/login", "nguoi" + i);
            addToCart(session, sofa, 1);
            tasks.add(() -> post("/api/customer/orders", session, orderForm("QR", "MOTLUOT"))
                    .andReturn().getResponse().getStatus());
        }
        assertEquals(1, run(tasks).stream().filter(value -> value == 201).count());
        assertEquals(49, stock(sofa));

        // Cùng một thông báo tiền vào đến 4 lần cùng lúc, đồng thời khách bấm hủy
        String code = jdbc.queryForObject("select order_code from orders", String.class);
        List<Callable<Integer>> payments = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            payments.add(() -> pay(9, code, 1_080_000).andReturn().getResponse().getStatus());
        }
        run(payments).forEach(value -> assertEquals(200, value));
        assertEquals(1, count("select count(*) from payment where status = 'PAID'"));
        assertEquals(1, count("select count(*) from event_log where event_name = 'PURCHASE'"));
    }

    @Test
    @DisplayName("Nhân viên lập đơn tại cửa hàng; khách không xem được đơn của người khác")
    void storeOrderAndOwnership() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        long buyer = insertCustomer("khachla", null, null);
        String form = "{\"customerId\": %d, \"items\": [{\"productId\": %d, \"quantity\": 1}], \"order\": %s}";
        post("/api/staff/orders", staff, form.formatted(buyer, sofa, orderForm("COD", null)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.customerName").exists());
        String order = orderForm("COD", null).replaceFirst("\\{",
                "{\"customerName\": \"Trần Bình\", \"customerPhone\": \"0912345678\", \"note\": \"Gọi trước\","
                        + "\"receiverName\": \"Lê Cúc\", \"receiverPhone\": \"0987654321\",");
        long id = ((Number) json(post("/api/staff/orders", staff, form.formatted(buyer, sofa, order))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.staffName").value("Tên nhanvien"))
                .andExpect(jsonPath("$.customer.fullName").value("Trần Bình"))
                .andExpect(jsonPath("$.installTeamName").value("Đội 1")), "$.order.id")).longValue();
        assertEquals(0, count("select count(*) from event_log"));
        read("/api/customer/orders/" + id, customer).andExpect(status().isNotFound());
        cancel(id, "{}").andExpect(status().isNotFound());
        read("/api/customer/orders/" + id + "/invoice", customer).andExpect(status().isNotFound());
        read("/api/staff/orders?keyword=0912345678&status=DEPOSITED&fromDate=" + LocalDate.now(), staff)
                .andExpect(jsonPath("$.totalElements").value(1));
        read("/api/staff/install-schedule?fromDate=" + installDate() + "&toDate=" + installDate(), staff)
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].receiverName").value("Lê Cúc"))
                .andExpect(jsonPath("$[0].note").value("Gọi trước"));
        read("/api/staff/orders?keyword=0987654321", staff).andExpect(jsonPath("$.totalElements").value(1));
        post("/api/staff/orders/" + id + "/cancel", staff, "{\"reason\": \"UNREACHABLE\"}").andExpect(status().isOk());
    }

    @Test
    @DisplayName("Không chọn được ngày giao sớm hơn ngày xe tới nơi")
    void rejectDateBeforeArrival() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        addToCart(customer, sofa, 1);
        // Hà Nội cách cửa hàng hơn 1.000 km, xe phải đi nhiều ngày
        String place = "{\"lat\": 21.0285, \"lng\": 105.8542, \"installDate\": \"%s\"}";
        ResultActions preview = post("/api/customer/orders/preview", customer, place.formatted(installDate()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distanceKm").value(org.hamcrest.Matchers.greaterThan(1000.0)))
                .andExpect(jsonPath("$.estimatedArrivalAt").value(org.hamcrest.Matchers.nullValue()));
        String earliest = json(preview, "$.earliestInstallDate");
        assertTrue(LocalDate.parse(earliest).isAfter(installDate()));

        String form = orderForm("COD", null).replace("10.8506", "21.0285").replace("106.7719", "105.8542");
        post("/api/customer/orders", customer, form).andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.installDate").exists());
        assertEquals(5, stock(sofa));
        post("/api/customer/orders/preview", customer, place.formatted(earliest))
                .andExpect(jsonPath("$.estimatedArrivalAt").value(org.hamcrest.Matchers.startsWith(earliest)));
        post("/api/customer/orders", customer, form.replace(installDate().toString(), earliest))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Không đặt được khi giỏ trống, ngày lắp không hợp lệ hoặc hàng ngừng bán")
    void rejectBadOrder() throws Exception {
        post("/api/customer/orders", customer, orderForm("COD", null)).andExpect(status().isBadRequest());
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 5, false);
        addToCart(customer, sofa, 1);
        // Chưa chọn ngày lắp vẫn tính thử được tiền
        post("/api/customer/orders/preview", customer, "{\"lat\": 10.8506, \"lng\": 106.7719}").andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedArrivalAt").value(org.hamcrest.Matchers.nullValue()));
        String today = orderForm("COD", null).replace(installDate().toString(), LocalDate.now().toString());
        post("/api/customer/orders", customer, today).andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.installDate").exists());
        assertEquals(5, stock(sofa));
        assertEquals(0, count("select count(*) from orders"));
        send(HttpMethod.PATCH, "/api/admin/products/" + sofa + "/active", admin, "{\"active\": false}");
        post("/api/customer/orders", customer, orderForm("COD", null)).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Đổi sản phẩm trong gói khi còn đơn: đơn cũ giữ các món lúc đặt, hủy thì trả kho đúng món đã bán")
    void changePackageInUse() throws Exception {
        long sofa = createProduct("Sofa", "SOFA", 1_000_000, 9, false);
        long lamp = createProduct("Đèn", "LAMP", 200_000, 9, false);
        long pack = createPackage("Gói", 5_000_000, sofa, 2);
        post("/api/customer/cart/items", customer, "{\"packageId\": " + pack + ", \"quantity\": 2}");
        addToCart(customer, sofa, 1);
        long order = id(post("/api/customer/orders", customer, orderForm("COD", null))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.itemsTotal").value(11_000_000)));
        assertEquals(2, count("select count(*) from order_item where package_id is not null"));
        assertEquals(4, count("select quantity from order_item where package_id is not null and product_id is not null"
                + " and unit_price is null and line_total is null"));
        assertEquals(4, stock(sofa));

        String path = "/api/admin/packages/" + pack;
        int room = json(read(path, admin), "$.rooms[0].id");
        send(HttpMethod.PUT, path + "/rooms", admin, roomForm(room, lamp, 3)).andExpect(status().isOk());
        read("/api/customer/orders/" + order, customer)
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].packageItems.length()").value(1))
                .andExpect(jsonPath("$.items[0].packageItems[0].name").value("Sofa"))
                .andExpect(jsonPath("$.items[0].packageItems[0].quantity").value(2))
                .andExpect(jsonPath("$.items[1].packageItems.length()").value(0));
        cancel(order, "{}");
        assertEquals(9, stock(sofa));
        assertEquals(9, stock(lamp));
    }

    private List<Integer> run(List<Callable<Integer>> tasks) throws Exception {
        try (var executor = Executors.newFixedThreadPool(tasks.size())) {
            List<Integer> results = new ArrayList<>();
            for (var future : executor.invokeAll(tasks)) {
                results.add(future.get());
            }
            return results;
        }
    }

    private void createVoucher(String code, int percent, long minValue, Long maxDiscount, String type, int limit)
            throws Exception {
        long policy = id(post("/api/admin/voucher-policies", admin, """
                {"name": "Chính sách", "minOrderValue": %d, "maxDiscountAmount": %s,
                 "productType": %s}
                """.formatted(minValue, maxDiscount, type == null ? "null" : "\"" + type + "\"")));
        LocalDateTime now = LocalDateTime.now().withNano(0);
        post("/api/admin/vouchers", admin, """
                {"code": "%s", "policyId": %d, "discountPercent": %d, "startAt": "%s", "endAt": "%s", "usageLimit": %d}
                """.formatted(code, policy, percent, now.minusDays(1), now.plusDays(1), limit)).andExpect(status().isCreated());
    }

    private ResultActions preview(String voucher) throws Exception {
        return post("/api/customer/orders/preview", customer, """
                {"lat": 10.8506, "lng": 106.7719, "installDate": "%s", "voucherCode": "%s"}
                """.formatted(installDate(), voucher)).andExpect(status().isOk());
    }

    private ResultActions move(long order, String status, String collectedBy) throws Exception {
        return send(HttpMethod.PATCH, "/api/staff/orders/" + order + "/status", staff,
                "{\"status\": \"" + status + "\"" + (collectedBy == null ? "" : ", \"collectedBy\": \"" + collectedBy + "\"") + "}");
    }

    private ResultActions cancel(long order, String form) throws Exception {
        return post("/api/customer/orders/" + order + "/cancel", customer, form);
    }

    private ResultActions pay(long txnId, String content, long amount) throws Exception {
        String body = webhookBody(txnId, content, amount);
        long now = Instant.now().getEpochSecond();
        return webhook(body, now, sign(body, now));
    }

    // Gửi như SePay: không đăng nhập, không có mã CSRF
    private ResultActions webhook(String body, long timestamp, String signature) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/webhooks/sepay")
                .contentType(MediaType.APPLICATION_JSON).content(body)
                .header("X-SePay-Timestamp", timestamp).header("X-SePay-Signature", signature));
    }

    private String webhookBody(long txnId, String content, long amount) {
        return """
                {"id": %d, "gateway": "Vietcombank", "transactionDate": "2026-12-28 10:00:00",
                 "accountNumber": "0123456789", "subAccount": null, "code": null, "content": "%s chuyển tiền",
                 "transferType": "in", "description": "", "transferAmount": %d, "accumulated": 0, "referenceCode": "A"}
                """.formatted(txnId, content, amount);
    }

    private String sign(String body, long timestamp) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("khoa-bi-mat-de-test".getBytes(), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(
                mac.doFinal((timestamp + "." + body).getBytes(StandardCharsets.UTF_8)));
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    private static MockMultipartFile video() {
        return new MockMultipartFile("files", "a.mp4", "video/mp4",
                new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 'm', 'p', '4', '2', 0, 0, 0, 0});
    }
}
