package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.auditlog.ResponseAuditLog;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.report.ResponsePaymentResult;
import com.smartfurniture.dto.report.ResponseSafetyAlert;
import com.smartfurniture.service.AuditAction;
import com.smartfurniture.service.SafetyService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Quản trị viên xem cảnh báo an toàn và nhật ký thao tác. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class SafetyController {

    private final SafetyService safetyService;

    @GetMapping("/alerts")
    List<ResponseSafetyAlert> getAlerts() {
        return safetyService.getAlerts();
    }

    @GetMapping("/payment-results")
    List<ResponsePaymentResult> getPaymentResults(@RequestParam(defaultValue = "30") @Min(1) @Max(366) int days) {
        return safetyService.getPaymentResults(days);
    }

    @GetMapping("/audit-logs")
    ResponsePage<ResponseAuditLog> searchLogs(@RequestParam(required = false) AuditAction action,
                                              @RequestParam LocalDate fromDate, @RequestParam LocalDate toDate,
                                              @RequestParam(defaultValue = "0") @Min(0) int page) {
        return safetyService.searchLogs(action, fromDate, toDate, page);
    }
}
