package com.smartfurniture.service;

import com.smartfurniture.entity.AuditLog;
import com.smartfurniture.repository.AuditLogRepository;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.StaffRepository;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/** Ghi nhật ký các thao tác nhạy cảm. */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    // Tên bảng của đối tượng bị tác động
    public static final String CUSTOMER = "customer";
    public static final String STAFF = "staff";
    public static final String PRODUCT = "product";
    public static final String PACKAGE = "package";
    public static final String VOUCHER = "voucher";
    public static final String CAMPAIGN = "campaign";
    public static final String ORDER = "orders";
    public static final String RETURN = "return_request";

    private final AuditLogRepository auditLogRepository;
    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;

    // Yêu cầu đang xử lý, Spring tự đưa vào đúng yêu cầu của từng người
    private final HttpServletRequest request;

    /**
     * Ghi một dòng nhật ký.
     *
     * @param actor      người thao tác, để trống nếu chưa đăng nhập
     * @param targetType bảng của đối tượng bị tác động, để trống nếu không có
     * @param targetId   id của đối tượng bị tác động, để trống nếu không có
     * @param detail     thông tin thêm, để trống nếu không cần. Không đưa mật khẩu vào đây
     */
    public void write(AuditAction action, CurrentUser actor, String targetType, Long targetId,
                      Map<String, Object> detail) {
        AuditLog log = new AuditLog();
        log.setAction(action.name());
        if (actor != null && actor.role() == UserRole.CUSTOMER) {
            log.setCustomer(customerRepository.getReferenceById(actor.id()));
        } else if (actor != null) {
            log.setStaff(staffRepository.getReferenceById(actor.id()));
        }
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setIpAddress(request.getRemoteAddr());
        auditLogRepository.save(log);
    }
}
