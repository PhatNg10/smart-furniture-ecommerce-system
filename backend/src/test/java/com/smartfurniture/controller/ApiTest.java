package com.smartfurniture.controller;

import com.jayway.jsonpath.JsonPath;
import com.smartfurniture.service.InstallSlotService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.smartfurniture.service.LoginLimitService;

/**
 * Phần dùng chung của các test API: tài khoản mẫu, đăng nhập và gửi yêu cầu.
 * Dữ liệu được lưu thật như khi chạy, sau mỗi test thì xóa hết.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTest {

    // Dữ liệu có sẵn do Flyway tạo, không được xóa
    private static final Set<String> KEPT_TABLES = Set.of("flyway_schema_history", "province", "ward", "install_team");

    static final String PASSWORD = "matkhau123";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    InstallSlotService installSlotService;

    @Autowired
    LoginLimitService loginLimitService;

    Cookie csrf;
    Cookie customer;
    Cookie staff;
    Cookie admin;
    long customerId;

    @BeforeEach
    void prepare() throws Exception {
        // Dọn cả trước khi chạy, phòng khi lần chạy trước bị dừng giữa chừng
        deleteData();
        // Số lần đăng nhập sai nằm trong bộ nhớ nên phải xóa riêng
        ((Map<?, ?>) ReflectionTestUtils.getField(loginLimitService, "tries")).clear();
        installSlotService.createMissingSlots();
        customerId = insertCustomer("khach", "Nguyễn Văn An", "0901234567");
        insertStaff("nhanvien", "STAFF");
        insertStaff("quantri", "ADMIN");
        csrf = mvc.perform(get("/api/auth/me")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        customer = login("/api/auth/login", "khach");
        staff = login("/api/auth/login", "nhanvien");
        admin = login("/api/auth/login", "quantri");
    }

    @AfterEach
    void deleteData() {
        List<String> tables = jdbc.queryForList(
                "select table_name from information_schema.tables where table_schema = database()", String.class);
        jdbc.execute((java.sql.Connection connection) -> {
            try (var statement = connection.createStatement()) {
                statement.execute("set foreign_key_checks = 0");
                for (String table : tables) {
                    if (!KEPT_TABLES.contains(table)) {
                        statement.execute("delete from `" + table + "`");
                    }
                }
                statement.execute("set foreign_key_checks = 1");
            }
            return null;
        });
    }

    long insertCustomer(String username, String fullName, String phone) {
        jdbc.update("""
                insert into customer (email, username, password_hash, full_name, phone, email_opt_in, is_active, created_at)
                values (?, ?, ?, ?, ?, true, true, now())
                """, username + "@gmail.com", username, passwordEncoder.encode(PASSWORD), fullName, phone);
        return jdbc.queryForObject("select id from customer where username = ?", Long.class, username);
    }

    void insertStaff(String username, String type) {
        jdbc.update("""
                insert into staff (email, username, password_hash, full_name, phone, address, type, is_active, created_at)
                values (?, ?, ?, ?, '0901234567', '1 Lê Lợi', ?, true, now())
                """, username + "@shop.vn", username, passwordEncoder.encode(PASSWORD), "Tên " + username, type);
    }

    Cookie login(String path, String username) throws Exception {
        Cookie session = send(HttpMethod.POST, path, null,
                "{\"login\": \"" + username + "\", \"password\": \"" + PASSWORD + "\"}")
                .andReturn().getResponse().getCookie("SESSION");
        if (session == null) {
            throw new IllegalStateException("Không đăng nhập được: " + username);
        }
        return session;
    }

    ResultActions send(HttpMethod method, String path, Cookie session, String json) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, path)
                .cookie(csrf).header("X-XSRF-TOKEN", csrf.getValue());
        if (session != null) {
            builder.cookie(session);
        }
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(builder);
    }

    ResultActions read(String path, Cookie session) throws Exception {
        return send(HttpMethod.GET, path, session, null);
    }

    ResultActions post(String path, Cookie session, String json) throws Exception {
        return send(HttpMethod.POST, path, session, json);
    }

    ResultActions upload(String path, Cookie session, MockMultipartFile... files) throws Exception {
        var builder = multipart(path);
        for (MockMultipartFile file : files) {
            builder.file(file);
        }
        return mvc.perform(builder.cookie(csrf, session).header("X-XSRF-TOKEN", csrf.getValue()));
    }

    static <T> T json(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8), path);
    }

    static long id(ResultActions result) throws Exception {
        return ((Number) json(result, "$.id")).longValue();
    }

    static MockMultipartFile image(String partName) {
        return new MockMultipartFile(partName, "anh.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0, 0, 0, 0, 0});
    }

    /** Tạo sản phẩm qua API của quản trị viên, trả về id. */
    long createProduct(String name, String type, long price, int stock, boolean requiresDeposit) throws Exception {
        String url = json(upload("/api/admin/files/images", admin, image("file")), "$.url");
        return id(post("/api/admin/products", admin, """
                {"name": "%s", "type": "%s", "price": %d, "lengthCm": 100, "widthCm": 50.5, "heightCm": 80,
                 "material": "Gỗ sồi", "color": "Nâu", "description": "Mô tả", "imageUrls": ["%s"],
                 "stockQty": %d, "requiresDeposit": %b}
                """.formatted(name, type, price, url, stock, requiresDeposit)));
    }

    long createPackage(String name, long price, long productId, int quantity) throws Exception {
        String url = json(upload("/api/admin/files/images", admin, image("file")), "$.url");
        long id = id(post("/api/admin/packages", admin, packageForm(name, price, url)));
        send(HttpMethod.PUT, "/api/admin/packages/" + id + "/rooms", admin, roomForm(null, productId, quantity))
                .andExpect(status().isOk());
        send(HttpMethod.PATCH, "/api/admin/packages/" + id + "/active", admin, "{\"active\": true}")
                .andExpect(status().isOk());
        return id;
    }

    static String packageForm(String name, long price, String imageUrl) {
        return """
                {"name": "%s", "apartmentType": "ONE_BEDROOM", "areaM2": 50, "packagePrice": %d, "description": "Mô tả",
                 "imageUrl": "%s"}
                """.formatted(name, price, imageUrl);
    }

    // Một phòng khách, trong đó có quantity món giống nhau
    static String roomForm(Integer roomId, long productId, int quantity) {
        String placement = "{\"productId\": %d, \"x\": -1.25, \"z\": 0.5, \"turn\": 1}".formatted(productId);
        return """
                {"rooms": [{"id": %d, "name": "Phòng khách", "lengthCm": 400, "widthCm": 300, "heightCm": 280,
                 "layout": [%s]}]}
                """.formatted(roomId, String.join(",", Collections.nCopies(quantity, placement)));
    }

    void addToCart(Cookie session, long productId, int quantity) throws Exception {
        post("/api/customer/cart/items", session,
                "{\"productId\": " + productId + ", \"quantity\": " + quantity + "}");
    }

    static LocalDate installDate() {
        LocalDate date = LocalDate.now().plusDays(3);
        return date.getDayOfWeek() == DayOfWeek.MONDAY ? date.plusDays(1) : date;
    }

    static String orderForm(String method, String voucher) {
        return """
                {"addressText": "12 Lê Lợi", "wardCode": "00004", "lat": 10.8506, "lng": 106.7719,
                 "installDate": "%s", "checkoutMethod": "%s", "voucherCode": %s}
                """.formatted(installDate(), method, voucher == null ? "null" : "\"" + voucher + "\"");
    }

    int stock(long productId) {
        return jdbc.queryForObject("select stock_qty from product where id = ?", Integer.class, productId);
    }

    String orderStatus(long orderId) {
        return jdbc.queryForObject("select status from orders where id = ?", String.class, orderId);
    }
}
