package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.staff.RequestCreateStaff;
import com.smartfurniture.dto.staff.RequestUpdateStaff;
import com.smartfurniture.dto.staff.ResponseStaff;
import com.smartfurniture.entity.Staff;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.StaffRepository;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.LoginSessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/** Quản trị viên quản lý tài khoản nhân viên. */
@Service
@RequiredArgsConstructor
public class StaffService {

    private static final int PAGE_SIZE = 20;

    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginSessionManager loginSessionManager;
    private final AuditLogService auditLogService;

    public ResponsePage<ResponseStaff> getAll(int page) {
        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending());
        return ResponsePage.from(staffRepository.findAll(pageRequest).map(this::toResponse));
    }

    @Transactional
    public ResponseStaff create(RequestCreateStaff form, CurrentUser admin) {
        if (staffRepository.existsByEmail(form.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "email", "Email đã được dùng");
        }
        if (staffRepository.existsByUsername(form.username())) {
            throw new ApiException(HttpStatus.CONFLICT, "username", "Tên đăng nhập đã được dùng");
        }
        Staff staff = new Staff();
        staff.setEmail(form.email());
        staff.setUsername(form.username());
        staff.setPasswordHash(passwordEncoder.encode(form.password()));
        staff.setFullName(form.fullName());
        staff.setPhone(form.phone());
        staff.setAddress(form.address());
        staff.setType(form.type());
        staffRepository.save(staff);
        auditLogService.write(AuditAction.CREATE_STAFF, admin, AuditLogService.STAFF, staff.getId(),
                Map.of("type", form.type().name()));
        return toResponse(staff);
    }

    /** Sửa thông tin nhân viên. Đổi quyền thì nhân viên đó phải đăng nhập lại. */
    @Transactional
    public ResponseStaff update(Long staffId, RequestUpdateStaff form, CurrentUser admin) {
        Staff staff = findStaff(staffId);
        boolean typeChanged = staff.getType() != form.type();
        if (typeChanged) {
            checkNotSelf(staffId, admin, "Không thể tự đổi quyền của chính mình");
        }
        staff.setFullName(form.fullName());
        staff.setPhone(form.phone());
        staff.setAddress(form.address());
        staff.setType(form.type());
        auditLogService.write(AuditAction.UPDATE_STAFF, admin, AuditLogService.STAFF, staffId,
                Map.of("type", form.type().name()));
        if (typeChanged) {
            loginSessionManager.closeAll(CurrentUser.staffName(staffId));
        }
        return toResponse(staff);
    }

    /** Khóa hoặc mở khóa. Nhân viên bị khóa thì bị đăng xuất ngay. */
    @Transactional
    public ResponseStaff setActive(Long staffId, boolean active, CurrentUser admin) {
        checkNotSelf(staffId, admin, "Không thể tự khóa tài khoản của chính mình");
        Staff staff = findStaff(staffId);
        staff.setActive(active);
        auditLogService.write(active ? AuditAction.UNLOCK_ACCOUNT : AuditAction.LOCK_ACCOUNT, admin,
                AuditLogService.STAFF, staffId, null);
        if (!active) {
            loginSessionManager.closeAll(CurrentUser.staffName(staffId));
        }
        return toResponse(staff);
    }

    /** Đặt mật khẩu mới cho nhân viên quên mật khẩu. Nhân viên đó bị đăng xuất khỏi mọi thiết bị. */
    @Transactional
    public void setPassword(Long staffId, String password, CurrentUser admin) {
        checkNotSelf(staffId, admin, "Hãy đổi mật khẩu của chính mình ở mục đổi mật khẩu");
        findStaff(staffId).setPasswordHash(passwordEncoder.encode(password));
        auditLogService.write(AuditAction.RESET_PASSWORD, admin, AuditLogService.STAFF, staffId, null);
        loginSessionManager.closeAll(CurrentUser.staffName(staffId));
    }

    // Nhờ quy tắc này, hệ thống luôn còn ít nhất một quản trị viên đăng nhập được
    private void checkNotSelf(Long staffId, CurrentUser admin, String message) {
        if (staffId.equals(admin.id())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private Staff findStaff(Long staffId) {
        return staffRepository.findById(staffId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên"));
    }

    private ResponseStaff toResponse(Staff staff) {
        return new ResponseStaff(staff.getId(), staff.getEmail(), staff.getUsername(), staff.getFullName(),
                staff.getPhone(), staff.getAddress(), staff.getType(), staff.isActive(), staff.getCreatedAt());
    }
}
