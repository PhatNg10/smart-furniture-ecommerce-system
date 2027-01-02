package com.smartfurniture.service;

import com.smartfurniture.dto.auditlog.ResponseAuditLog;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.report.AlertType;
import com.smartfurniture.dto.report.ResponsePaymentResult;
import com.smartfurniture.dto.report.ResponseSafetyAlert;
import com.smartfurniture.entity.AuditLog;
import com.smartfurniture.repository.AuditLogRepository;
import com.smartfurniture.repository.EventLogRepository;
import com.smartfurniture.repository.OrderCancellationRepository;
import com.smartfurniture.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Các cảnh báo an toàn và nhật ký thao tác cho quản trị viên. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SafetyService {

    private static final int PAGE_SIZE = 20;

    // Ngưỡng cảnh báo: số lần xảy ra trong số ngày gần nhất
    private static final int LOGIN_DAYS = 1;
    private static final long LOGIN_COUNT = 5;
    private static final int CLICK_DAYS = 1;
    private static final long CLICK_COUNT = 20;
    private static final int PAYMENT_DAYS = 7;
    private static final int CANCEL_DAYS = 30;
    private static final long CANCEL_COUNT = 3;

    private final AuditLogRepository auditLogRepository;
    private final OrderCancellationRepository orderCancellationRepository;
    private final PaymentRepository paymentRepository;
    private final EventLogRepository eventLogRepository;

    public List<ResponseSafetyAlert> getAlerts() {
        LocalDateTime now = LocalDateTime.now();
        List<ResponseSafetyAlert> alerts = new ArrayList<>(findPaymentErrors(now));
        alerts.addAll(auditLogRepository.findAbnormalLogins(AuditAction.LOGIN_FAILED.name(),
                now.minusDays(LOGIN_DAYS), LOGIN_COUNT));
        alerts.addAll(orderCancellationRepository.findAbnormalCancels(now.minusDays(CANCEL_DAYS), CANCEL_COUNT));
        alerts.addAll(eventLogRepository.findAbnormalClicks(now.minusDays(CLICK_DAYS), CLICK_COUNT));
        return alerts;
    }

    /** Số lần nhận tiền thành công và số lần lỗi của từng ngày trong những ngày gần nhất. */
    public List<ResponsePaymentResult> getPaymentResults(int days) {
        LocalDate today = LocalDate.now();
        LocalDate first = today.minusDays(days - 1L);
        LocalDateTime from = first.atStartOfDay();
        LocalDateTime to = today.plusDays(1).atStartOfDay();
        Map<LocalDate, Long> received = byDate(paymentRepository.countReceivedByDate(from, to));
        Map<LocalDate, Long> errors = byDate(auditLogRepository.countByDate(AuditAction.PAYMENT_ERROR.name(), from, to));
        return first.datesUntil(today.plusDays(1))
                .map(date -> new ResponsePaymentResult(date, received.getOrDefault(date, 0L), errors.getOrDefault(date, 0L)))
                .toList();
    }

    private Map<LocalDate, Long> byDate(List<Object[]> rows) {
        return rows.stream().collect(Collectors.toMap(row -> (LocalDate) row[0], row -> (Long) row[1]));
    }

    /** Để trống loại thao tác thì xem tất cả. */
    public ResponsePage<ResponseAuditLog> searchLogs(AuditAction action, LocalDate fromDate, LocalDate toDate, int page) {
        return ResponsePage.from(auditLogRepository.search(action == null ? null : action.name(),
                fromDate.atStartOfDay(), toDate.plusDays(1).atStartOfDay(),
                PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending())).map(this::toResponse));
    }

    // Gộp các lỗi thanh toán theo nguyên nhân, xem từng lỗi trong nhật ký thao tác
    private List<ResponseSafetyAlert> findPaymentErrors(LocalDateTime now) {
        Map<String, List<AuditLog>> groups = auditLogRepository.search(AuditAction.PAYMENT_ERROR.name(),
                        now.minusDays(PAYMENT_DAYS), now.plusMinutes(1), Pageable.unpaged(Sort.by("id"))).stream()
                .collect(Collectors.groupingBy(log -> String.valueOf(log.getDetail().get("reason"))));
        return groups.entrySet().stream()
                .map(group -> new ResponseSafetyAlert(AlertType.PAYMENT_ERROR, group.getKey(), group.getValue().size(),
                        group.getValue().getFirst().getCreatedAt(), group.getValue().getLast().getCreatedAt()))
                .toList();
    }

    private ResponseAuditLog toResponse(AuditLog log) {
        String actor = null;
        if (log.getCustomer() != null) {
            actor = log.getCustomer().getUsername();
        } else if (log.getStaff() != null) {
            actor = log.getStaff().getUsername();
        }
        return new ResponseAuditLog(log.getId(), actor, log.getAction(), log.getTargetType(), log.getTargetId(),
                log.getDetail(), log.getIpAddress(), log.getCreatedAt());
    }
}
