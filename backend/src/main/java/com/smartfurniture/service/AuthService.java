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

    /** Khách, nhân viên và quản trị viên đăng nhập chung một chỗ, vai trò lấy theo tài khoản khớp mật khẩu. */
    public CurrentUser login(RequestLogin form) {
        loginLimitService.countTry(form.login());
        Customer customer = customerRepository.findByLogin(form.login()).orElse(null);
        Staff staff = staffRepository.findByLogin(form.login()).orElse(null);
        // Luôn so đủ hai lần để thời gian trả lời như nhau, tránh bị dò xem tài khoản nào tồn tại
        boolean customerMatches = passwordEncoder.matches(form.password(),
                customer == null ? dummyHash : customer.getPasswordHash()) && customer != null;
        boolean staffMatches = passwordEncoder.matches(form.password(),
                staff == null ? dummyHash : staff.getPasswordHash()) && staff != null;

        CurrentUser user;
        // Tên đăng nhập và mật khẩu trùng ở cả hai bảng thì ưu tiên tài khoản nhân viên
        if (staffMatches) {
            checkActive(staff.isActive(), AuditLogService.STAFF, staff.getId());
            UserRole role = staff.getType() == StaffType.ADMIN ? UserRole.ADMIN : UserRole.STAFF;
            user = new CurrentUser(staff.getId(), staff.getUsername(), role);
        } else if (customerMatches) {
            checkActive(customer.isActive(), AuditLogService.CUSTOMER, customer.getId());
            user = new CurrentUser(customer.getId(), customer.getUsername(), UserRole.CUSTOMER);
        } else {
            writeWrongPassword(customer, staff);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Sai tên đăng nhập hoặc mật khẩu");
        }
        loginLimitService.clear(form.login());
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

    // Chỉ báo bị khóa khi đã nhập đúng mật khẩu, để người ngoài không dò được tài khoản
    private void checkActive(boolean active, String accountType, Long accountId) {
        if (!active) {
            auditLogService.write(AuditAction.LOGIN_FAILED, null, accountType, accountId, null);
            throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa, hãy liên hệ cửa hàng");
        }
    }

    private void writeWrongPassword(Customer customer, Staff staff) {
        if (staff != null) {
            auditLogService.write(AuditAction.LOGIN_FAILED, null, AuditLogService.STAFF, staff.getId(), null);
        } else if (customer != null) {
            auditLogService.write(AuditAction.LOGIN_FAILED, null, AuditLogService.CUSTOMER, customer.getId(), null);
        } else {
            auditLogService.write(AuditAction.LOGIN_FAILED, null, null, null, null);
        }
    }
}
