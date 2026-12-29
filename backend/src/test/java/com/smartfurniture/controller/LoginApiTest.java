package com.smartfurniture.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test chặn dò mật khẩu và đặt lại mật khẩu nhân viên. */
class LoginApiTest extends ApiTest {

    @Test
    @DisplayName("Đăng nhập sai 5 lần thì bị chặn, đăng nhập đúng thì đếm lại từ đầu")
    void limitWrongLogin() throws Exception {
        String wrong = "{\"login\": \"khach\", \"password\": \"sai\"}";
        String right = "{\"login\": \"Khach\", \"password\": \"" + PASSWORD + "\"}";
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 4; i++) {
                post("/api/auth/login", null, wrong).andExpect(status().isUnauthorized());
            }
            post("/api/auth/login", null, right).andExpect(status().isOk());
        }
        for (int i = 0; i < 5; i++) {
            post("/api/auth/login", null, wrong).andExpect(status().isUnauthorized());
        }
        post("/api/auth/login", null, right).andExpect(status().isTooManyRequests());
        // Tài khoản khác không bị ảnh hưởng
        login("/api/staff/auth/login", "nhanvien");
    }

    @Test
    @DisplayName("Quản trị viên đặt lại mật khẩu cho nhân viên, không đặt cho chính mình")
    void setStaffPassword() throws Exception {
        long staffId = jdbc.queryForObject("select id from staff where username = 'nhanvien'", Long.class);
        long adminId = jdbc.queryForObject("select id from staff where username = 'quantri'", Long.class);
        String form = "{\"password\": \"matkhaumoi1\"}";
        send(HttpMethod.PUT, "/api/admin/staff/" + adminId + "/password", admin, form).andExpect(status().isBadRequest());
        send(HttpMethod.PUT, "/api/admin/staff/" + staffId + "/password", staff, form).andExpect(status().isForbidden());
        send(HttpMethod.PUT, "/api/admin/staff/" + staffId + "/password", admin, "{\"password\": \"1\"}")
                .andExpect(status().isBadRequest());
        send(HttpMethod.PUT, "/api/admin/staff/" + staffId + "/password", admin, form).andExpect(status().isNoContent());
        read("/api/auth/me", staff).andExpect(status().isUnauthorized());
        post("/api/staff/auth/login", null, "{\"login\": \"nhanvien\", \"password\": \"matkhaumoi1\"}")
                .andExpect(status().isOk());
    }
}
