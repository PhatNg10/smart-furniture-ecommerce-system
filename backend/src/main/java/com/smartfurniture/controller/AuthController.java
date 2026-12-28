package com.smartfurniture.controller;

import com.smartfurniture.dto.auth.RequestChangePassword;
import com.smartfurniture.dto.auth.RequestForgotPassword;
import com.smartfurniture.dto.auth.RequestLogin;
import com.smartfurniture.dto.auth.RequestResetPassword;
import com.smartfurniture.dto.auth.ResponseCurrentUser;
import com.smartfurniture.dto.customer.RequestRegister;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.LoginSessionManager;
import com.smartfurniture.service.AuthService;
import com.smartfurniture.service.PasswordResetService;
import com.smartfurniture.service.CustomerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Đăng ký, đăng nhập, đổi mật khẩu. Đăng xuất (POST /api/auth/logout) nằm trong SecurityConfig. */
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final CustomerService customerService;
    private final LoginSessionManager loginSessionManager;

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody RequestRegister form) {
        customerService.register(form);
    }

    @PostMapping("/api/auth/login")
    ResponseCurrentUser loginCustomer(@Valid @RequestBody RequestLogin form,
                                      HttpServletRequest request, HttpServletResponse response) {
        CurrentUser user = authService.loginCustomer(form);
        loginSessionManager.open(user, request, response);
        return authService.getCurrentUser(user);
    }

    // Trang đăng nhập riêng của nhân viên và quản trị viên
    @PostMapping("/api/staff/auth/login")
    ResponseCurrentUser loginStaff(@Valid @RequestBody RequestLogin form,
                                   HttpServletRequest request, HttpServletResponse response) {
        CurrentUser user = authService.loginStaff(form);
        loginSessionManager.open(user, request, response);
        return authService.getCurrentUser(user);
    }

    // Giao diện gọi khi mở trang để biết ai đang đăng nhập, chưa đăng nhập thì nhận lỗi 401
    @GetMapping("/api/auth/me")
    ResponseCurrentUser getCurrentUser(@AuthenticationPrincipal CurrentUser user) {
        return authService.getCurrentUser(user);
    }

    @PutMapping("/api/auth/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody RequestChangePassword form,
                        HttpSession session) {
        authService.changePassword(user, form, session.getId());
    }

    @PostMapping("/api/auth/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void forgotPassword(@Valid @RequestBody RequestForgotPassword form, HttpSession session) {
        passwordResetService.sendCode(form.email(), session);
    }

    @PostMapping("/api/auth/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@Valid @RequestBody RequestResetPassword form, HttpServletRequest request) {
        passwordResetService.reset(form, request.getSession(false));
    }
}
