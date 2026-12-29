package com.smartfurniture.service;

import com.smartfurniture.dto.auth.RequestChangePassword;
import com.smartfurniture.dto.auth.RequestLogin;
import com.smartfurniture.dto.auth.ResponseCurrentUser;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.enums.StaffType;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.StaffRepository;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.LoginSessionManager;
import com.smartfurniture.security.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kiểm tra đăng nhập, xem và đổi mật khẩu của người đang đăng nhập. */
@Service
public class AuthService {

    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginSessionManager loginSessionManager;
    private final AuditLogService auditLogService;
    private final LoginLimitService loginLimitService;
    // Mật khẩu giả, dùng khi không tìm thấy tài khoản
    private final String dummyHash;

    public AuthService(CustomerRepository customerRepository, StaffRepository staffRepository,
                       PasswordEncoder passwordEncoder, LoginSessionManager loginSessionManager,
                       AuditLogService auditLogService, LoginLimitService loginLimitService) {
        this.loginLimitService = loginLimitService;
        this.customerRepository = customerRepository;
        this.staffRepository = staffRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginSessionManager = loginSessionManager;
        this.auditLogService = auditLogService;
        this.dummyHash = passwordEncoder.encode("khong-co-tai-khoan");
    }

    public CurrentUser loginCustomer(RequestLogin form) {
        loginLimitService.countTry(AuditLogService.CUSTOMER, form.login());
        Customer customer = customerRepository.findByLogin(form.login()).orElse(null);
        if (customer == null) {
            throw accountNotFound(form.password());
        }
        checkLogin(form.password(), customer.getPasswordHash(), customer.isActive(),
                AuditLogService.CUSTOMER, customer.getId());
        loginLimitService.clear(AuditLogService.CUSTOMER, form.login());
        CurrentUser user = new CurrentUser(customer.getId(), customer.getUsername(), UserRole.CUSTOMER);
        auditLogService.write(AuditAction.LOGIN, user, null, null, null);
        return user;
    }

    public CurrentUser loginStaff(RequestLogin form) {
        loginLimitService.countTry(AuditLogService.STAFF, form.login());
        Staff staff = staffRepository.findByLogin(form.login()).orElse(null);
        if (staff == null) {
            throw accountNotFound(form.password());
        }
        checkLogin(form.password(), staff.getPasswordHash(), staff.isActive(),
                AuditLogService.STAFF, staff.getId());
        loginLimitService.clear(AuditLogService.STAFF, form.login());
        UserRole role = staff.getType() == StaffType.ADMIN ? UserRole.ADMIN : UserRole.STAFF;
        CurrentUser user = new CurrentUser(staff.getId(), staff.getUsername(), role);
        auditLogService.write(AuditAction.LOGIN, user, null, null, null);
        return user;
    }

    public ResponseCurrentUser getCurrentUser(CurrentUser user) {
        String fullName = user.role() == UserRole.CUSTOMER
                ? customerRepository.findById(user.id()).orElseThrow().getFullName()
                : staffRepository.findById(user.id()).orElseThrow().getFullName();
        return new ResponseCurrentUser(user.id(), user.username(), fullName, user.role());
    }

    /** Đổi mật khẩu rồi đăng xuất tài khoản này khỏi các thiết bị khác. */
    @Transactional
    public void changePassword(CurrentUser user, RequestChangePassword form, String sessionId) {
        if (user.role() == UserRole.CUSTOMER) {
            Customer customer = customerRepository.findById(user.id()).orElseThrow();
            customer.setPasswordHash(newHash(form, customer.getPasswordHash()));
        } else {
            Staff staff = staffRepository.findById(user.id()).orElseThrow();
            staff.setPasswordHash(newHash(form, staff.getPasswordHash()));
        }
        auditLogService.write(AuditAction.CHANGE_PASSWORD, user, null, null, null);
        loginSessionManager.closeAllExcept(user.getName(), sessionId);
    }

    private String newHash(RequestChangePassword form, String currentHash) {
        if (!passwordEncoder.matches(form.currentPassword(), currentHash)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "currentPassword", "Mật khẩu hiện tại không đúng");
        }
        return passwordEncoder.encode(form.newPassword());
    }

    private void checkLogin(String password, String passwordHash, boolean active, String accountType, Long accountId) {
        if (!passwordEncoder.matches(password, passwordHash)) {
            auditLogService.write(AuditAction.LOGIN_FAILED, null, accountType, accountId, null);
            throw wrongLogin();
        }
        // Chỉ báo bị khóa khi đã nhập đúng mật khẩu, để người ngoài không dò được tài khoản
        if (!active) {
            auditLogService.write(AuditAction.LOGIN_FAILED, null, accountType, accountId, null);
            throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa, hãy liên hệ cửa hàng");
        }
    }

    private ApiException accountNotFound(String password) {
        // Vẫn so mật khẩu để thời gian trả lời giống khi có tài khoản, tránh bị dò xem tài khoản nào tồn tại
        passwordEncoder.matches(password, dummyHash);
        auditLogService.write(AuditAction.LOGIN_FAILED, null, null, null, null);
        return wrongLogin();
    }

    private ApiException wrongLogin() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Sai tên đăng nhập hoặc mật khẩu");
    }
}
