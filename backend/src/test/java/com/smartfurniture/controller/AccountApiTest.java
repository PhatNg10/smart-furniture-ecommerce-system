package com.smartfurniture.controller;

import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.enums.StaffType;
import com.smartfurniture.repository.AuditLogRepository;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.StaffRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test API tài khoản và phân quyền, chạy qua đủ các lớp từ bảo mật đến MySQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Mỗi test chạy xong thì dữ liệu được hoàn lại như cũ
@Transactional
class AccountApiTest {

    static final String PASSWORD = "matkhau123";

    @Autowired
    MockMvc mvc;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    StaffRepository staffRepository;

    @Autowired
    AuditLogRepository auditLogRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JdbcTemplate jdbc;

    Cookie csrfCookie;
    Long customerId;
    Long staffId;
    Long adminId;

    @BeforeEach
    void createAccounts() {
        Customer customer = new Customer();
        customer.setEmail("khach@gmail.com");
        customer.setUsername("khach");
        customer.setPasswordHash(passwordEncoder.encode(PASSWORD));
        customerId = customerRepository.saveAndFlush(customer).getId();
        staffId = createStaff("nhanvien", StaffType.STAFF);
        adminId = createStaff("quantri", StaffType.ADMIN);
    }

    // Làm giống giao diện: lấy cookie XSRF-TOKEN rồi gửi lại trong header ở các yêu cầu sau
    @BeforeEach
    void getCsrfToken() throws Exception {
        csrfCookie = mvc.perform(get("/api/auth/me")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(csrfCookie);
    }

    // Phiên đăng nhập được lưu riêng nên không tự hoàn lại theo test, phải xóa sau khi test kết thúc
    @AfterTransaction
    void deleteSessions() {
        jdbc.update("delete from SPRING_SESSION");
    }

    @Test
    @DisplayName("Đăng ký rồi đăng nhập được, mật khẩu lưu ở dạng băm")
    void registerThenLogin() throws Exception {
        String form = """
                {"email": "moi@gmail.com", "username": "khachmoi", "password": "matkhau123", "emailOptIn": true}
                """;
        send(HttpMethod.POST, "/api/auth/register", null, form).andExpect(status().isCreated());

        Customer saved = customerRepository.findByLogin("khachmoi").orElseThrow();
        assertNotEquals(PASSWORD, saved.getPasswordHash());
        assertTrue(saved.isEmailOptIn());

        Cookie session = login("/api/auth/login", "moi@gmail.com", PASSWORD);
        send(HttpMethod.GET, "/api/auth/me", session, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("khachmoi"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    @DisplayName("Đăng ký trùng email hoặc nhập sai quy tắc thì báo đúng trường bị lỗi")
    void registerInvalid() throws Exception {
        send(HttpMethod.POST, "/api/auth/register", null, """
                {"email": "khach@gmail.com", "username": "khachmoi", "password": "matkhau123"}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email").value("Email đã được dùng"));

        send(HttpMethod.POST, "/api/auth/register", null, """
                {"email": "", "username": "a", "password": "ngan"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value("Không được để trống"))
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        send(HttpMethod.POST, "/api/auth/register", null, "{sai json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Yêu cầu không hợp lệ"));
    }

    @Test
    @DisplayName("Sai mật khẩu và tài khoản không tồn tại báo giống nhau, có ghi nhật ký")
    void loginFailed() throws Exception {
        long before = auditLogRepository.count();
        for (String username : new String[]{"khach", "khongco"}) {
            send(HttpMethod.POST, "/api/auth/login", null, loginForm(username, "saimatkhau"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Sai tên đăng nhập hoặc mật khẩu"));
        }
        assertEquals(before + 2, auditLogRepository.count());
    }

    @Test
    @DisplayName("Đăng nhập chung một chỗ, vai trò lấy theo tài khoản")
    void sharedLogin() throws Exception {
        String[][] accounts = {{"khach", "CUSTOMER"}, {"nhanvien", "STAFF"}, {"quantri", "ADMIN"}};
        for (String[] account : accounts) {
            send(HttpMethod.POST, "/api/auth/login", null, loginForm(account[0], PASSWORD))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.role").value(account[1]));
        }
        // Khách đặt tên đăng nhập trùng với nhân viên thì mật khẩu quyết định vào tài khoản nào
        Customer customer = customerRepository.findById(customerId).orElseThrow();
        customer.setUsername("nhanvien");
        customer.setPasswordHash(passwordEncoder.encode("matkhaukhach"));
        customerRepository.saveAndFlush(customer);
        send(HttpMethod.POST, "/api/auth/login", null, loginForm("nhanvien", "matkhaukhach"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
        send(HttpMethod.POST, "/api/auth/login", null, loginForm("nhanvien", PASSWORD))
                .andExpect(jsonPath("$.role").value("STAFF"));
    }

    @Test
    @DisplayName("Mỗi vai trò chỉ vào được chức năng của mình")
    void permissions() throws Exception {
        Cookie customer = login("/api/auth/login", "khach", PASSWORD);
        Cookie staff = login("/api/auth/login", "nhanvien", PASSWORD);
        Cookie admin = login("/api/auth/login", "quantri", PASSWORD);

        checkAccess("/api/customer/profile", 401, null);
        checkAccess("/api/customer/profile", 200, customer);
        checkAccess("/api/customer/profile", 403, staff);
        checkAccess("/api/customer/profile", 403, admin);

        checkAccess("/api/staff/customers", 401, null);
        checkAccess("/api/staff/customers", 403, customer);
        checkAccess("/api/staff/customers", 200, staff);
        checkAccess("/api/staff/customers", 200, admin);

        checkAccess("/api/admin/staff", 401, null);
        checkAccess("/api/admin/staff", 403, customer);
        checkAccess("/api/admin/staff", 403, staff);
        checkAccess("/api/admin/staff", 200, admin);
    }

    @Test
    @DisplayName("Yêu cầu thiếu mã CSRF bị chặn, mã lấy từ cookie thì dùng được")
    void csrfProtection() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginForm("khach", PASSWORD)))
                .andExpect(status().isForbidden());

        login("/api/auth/login", "khach", PASSWORD);
    }

    @Test
    @DisplayName("Đăng xuất thì phiên không dùng được nữa")
    void logout() throws Exception {
        Cookie session = login("/api/auth/login", "khach", PASSWORD);
        send(HttpMethod.POST, "/api/auth/logout", session, null).andExpect(status().isNoContent());
        checkAccess("/api/auth/me", 401, session);
    }

    @Test
    @DisplayName("Đổi mật khẩu: giữ phiên đang dùng, đóng phiên ở thiết bị khác")
    void changePassword() throws Exception {
        Cookie thisDevice = login("/api/auth/login", "khach", PASSWORD);
        Cookie otherDevice = login("/api/auth/login", "khach", PASSWORD);

        send(HttpMethod.PUT, "/api/auth/password", thisDevice, """
                {"currentPassword": "saimatkhau", "newPassword": "matkhaumoi"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.currentPassword").exists());

        send(HttpMethod.PUT, "/api/auth/password", thisDevice, """
                {"currentPassword": "matkhau123", "newPassword": "matkhaumoi"}
                """).andExpect(status().isNoContent());

        checkAccess("/api/auth/me", 200, thisDevice);
        checkAccess("/api/auth/me", 401, otherDevice);
        send(HttpMethod.POST, "/api/auth/login", null, loginForm("khach", PASSWORD))
                .andExpect(status().isUnauthorized());
        login("/api/auth/login", "khach", "matkhaumoi");
    }

    @Test
    @DisplayName("Khách sửa hồ sơ, trường không gửi lên thì giữ nguyên")
    void updateProfile() throws Exception {
        Cookie session = login("/api/auth/login", "khach", PASSWORD);
        send(HttpMethod.PATCH, "/api/customer/profile", session, """
                {"fullName": "Nguyễn An", "phone": "0901234567"}
                """).andExpect(status().isOk());
        send(HttpMethod.PATCH, "/api/customer/profile", session, """
                {"emailOptIn": true}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyễn An"))
                .andExpect(jsonPath("$.phone").value("0901234567"))
                .andExpect(jsonPath("$.emailOptIn").value(true));
    }

    @Test
    @DisplayName("Nhân viên tạo tài khoản cho khách, khách đăng nhập được bằng mật khẩu tạm")
    void staffCreatesCustomer() throws Exception {
        Cookie staff = login("/api/auth/login", "nhanvien", PASSWORD);
        send(HttpMethod.POST, "/api/staff/customers", staff, """
                {"email": "quay@gmail.com", "username": "khachquay", "password": "tamthoi123",
                 "fullName": "Trần Bình", "phone": "0912345678"}
                """).andExpect(status().isCreated());

        send(HttpMethod.GET, "/api/staff/customers?keyword=0912345678", staff, null)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].username").value("khachquay"));
        login("/api/auth/login", "khachquay", "tamthoi123");
    }

    @Test
    @DisplayName("Khóa tài khoản: bị đăng xuất ngay và không đăng nhập lại được")
    void lockAccount() throws Exception {
        Cookie admin = login("/api/auth/login", "quantri", PASSWORD);
        Cookie customer = login("/api/auth/login", "khach", PASSWORD);
        Cookie staff = login("/api/auth/login", "nhanvien", PASSWORD);

        send(HttpMethod.PATCH, "/api/admin/customers/" + customerId + "/active", admin, "{\"active\": false}")
                .andExpect(status().isOk());
        checkAccess("/api/auth/me", 401, customer);
        // Nhân viên có thể trùng id với khách, không được bị đăng xuất theo
        checkAccess("/api/auth/me", 200, staff);
        send(HttpMethod.POST, "/api/auth/login", null, loginForm("khach", PASSWORD))
                .andExpect(status().isForbidden());

        send(HttpMethod.PATCH, "/api/admin/customers/" + customerId + "/active", admin, "{\"active\": true}")
                .andExpect(status().isOk());
        login("/api/auth/login", "khach", PASSWORD);
    }

    @Test
    @DisplayName("Quản trị viên đổi quyền nhân viên thì nhân viên phải đăng nhập lại, không tự khóa được mình")
    void manageStaff() throws Exception {
        Cookie admin = login("/api/auth/login", "quantri", PASSWORD);
        Cookie staff = login("/api/auth/login", "nhanvien", PASSWORD);

        send(HttpMethod.PUT, "/api/admin/staff/" + staffId, admin, """
                {"fullName": "Lê Chi", "phone": "0901234567", "address": "1 Lê Lợi", "type": "ADMIN"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("ADMIN"));
        checkAccess("/api/auth/me", 401, staff);

        send(HttpMethod.PATCH, "/api/admin/staff/" + adminId + "/active", admin, "{\"active\": false}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.PATCH, "/api/admin/staff/0/active", admin, "{\"active\": false}")
                .andExpect(status().isNotFound());
        checkAccess("/api/admin/staff?page=-1", 400, admin);
    }

    private Long createStaff(String username, StaffType type) {
        Staff staff = new Staff();
        staff.setEmail(username + "@shop.vn");
        staff.setUsername(username);
        staff.setPasswordHash(passwordEncoder.encode(PASSWORD));
        staff.setFullName("Nhân viên " + username);
        staff.setPhone("0901234567");
        staff.setAddress("1 Lê Lợi");
        staff.setType(type);
        return staffRepository.saveAndFlush(staff).getId();
    }

    private static String loginForm(String login, String password) {
        return "{\"login\": \"" + login + "\", \"password\": \"" + password + "\"}";
    }

    /** Đăng nhập và trả về cookie của phiên. */
    private Cookie login(String url, String login, String password) throws Exception {
        Cookie session = send(HttpMethod.POST, url, null, loginForm(login, password))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("SESSION");
        assertNotNull(session);
        return session;
    }

    private void checkAccess(String url, int expectedStatus, Cookie session) throws Exception {
        send(HttpMethod.GET, url, session, null).andExpect(status().is(expectedStatus));
    }

    private ResultActions send(HttpMethod method, String url, Cookie session, String json) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, url)
                .cookie(csrfCookie).header("X-XSRF-TOKEN", csrfCookie.getValue());
        if (session != null) {
            builder.cookie(session);
        }
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(builder);
    }
}
