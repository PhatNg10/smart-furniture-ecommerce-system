package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.customer.RequestCreateCustomer;
import com.smartfurniture.dto.customer.RequestRegister;
import com.smartfurniture.dto.customer.RequestUpdateProfile;
import com.smartfurniture.dto.customer.ResponseCustomer;
import com.smartfurniture.dto.customer.ResponseProfile;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.LoginSessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Đăng ký, hồ sơ và quản lý tài khoản khách hàng. */
@Service
@RequiredArgsConstructor
public class CustomerService {

    private static final int PAGE_SIZE = 20;

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginSessionManager loginSessionManager;
    private final AuditLogService auditLogService;

    /** Khách tự đăng ký trên website. */
    @Transactional
    public void register(RequestRegister form) {
        Customer customer = newCustomer(form.email(), form.username(), form.password());
        customer.setEmailOptIn(Boolean.TRUE.equals(form.emailOptIn()));
        customerRepository.save(customer);
    }

    /** Nhân viên tạo tài khoản cho khách tại cửa hàng. */
    @Transactional
    public ResponseCustomer createByStaff(RequestCreateCustomer form, CurrentUser staff) {
        Customer customer = newCustomer(form.email(), form.username(), form.password());
        customer.setFullName(form.fullName());
        customer.setPhone(form.phone());
        customerRepository.save(customer);
        auditLogService.write(AuditAction.CREATE_CUSTOMER, staff, AuditLogService.CUSTOMER, customer.getId(), null);
        return toResponse(customer);
    }

    public ResponsePage<ResponseCustomer> search(String keyword, int page) {
        String cleanKeyword = keyword == null || keyword.isBlank() ? null : keyword.strip();
        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending());
        return ResponsePage.from(customerRepository.search(cleanKeyword, pageRequest).map(this::toResponse));
    }

    public ResponseProfile getProfile(Long customerId) {
        return toProfile(customerRepository.findById(customerId).orElseThrow());
    }

    /** Sửa hồ sơ, trường nào không gửi lên thì giữ nguyên. */
    @Transactional
    public ResponseProfile updateProfile(Long customerId, RequestUpdateProfile form) {
        Customer customer = customerRepository.findById(customerId).orElseThrow();
        if (form.fullName() != null) {
            customer.setFullName(form.fullName());
        }
        if (form.phone() != null) {
            customer.setPhone(form.phone());
        }
        if (form.emailOptIn() != null) {
            customer.setEmailOptIn(form.emailOptIn());
        }
        return toProfile(customer);
    }

    /** Khóa hoặc mở khóa. Khách bị khóa thì bị đăng xuất ngay. */
    @Transactional
    public ResponseCustomer setActive(Long customerId, boolean active, CurrentUser admin) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy khách hàng"));
        customer.setActive(active);
        auditLogService.write(active ? AuditAction.UNLOCK_ACCOUNT : AuditAction.LOCK_ACCOUNT, admin,
                AuditLogService.CUSTOMER, customerId, null);
        if (!active) {
            loginSessionManager.closeAll(CurrentUser.customerName(customerId));
        }
        return toResponse(customer);
    }

    private Customer newCustomer(String email, String username, String password) {
        if (customerRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "email", "Email đã được dùng");
        }
        if (customerRepository.existsByUsername(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "username", "Tên đăng nhập đã được dùng");
        }
        Customer customer = new Customer();
        customer.setEmail(email);
        customer.setUsername(username);
        customer.setPasswordHash(passwordEncoder.encode(password));
        return customer;
    }

    ResponseCustomer toResponse(Customer customer) {
        return new ResponseCustomer(customer.getId(), customer.getEmail(), customer.getUsername(),
                customer.getFullName(), customer.getPhone(), customer.isActive(), customer.getCreatedAt());
    }

    private ResponseProfile toProfile(Customer customer) {
        return new ResponseProfile(customer.getEmail(), customer.getUsername(), customer.getFullName(),
                customer.getPhone(), customer.isEmailOptIn());
    }
}
