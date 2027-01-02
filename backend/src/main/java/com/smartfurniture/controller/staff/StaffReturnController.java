package com.smartfurniture.controller.staff;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.returnrequest.RequestRejectReturn;
import com.smartfurniture.dto.returnrequest.ResponseReturn;
import com.smartfurniture.entity.enums.ReturnStatus;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.ReturnService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Nhân viên duyệt yêu cầu hoàn trả. */
@RestController
@RequestMapping("/api/staff/returns")
@RequiredArgsConstructor
public class StaffReturnController {

    private final ReturnService returnService;

    @GetMapping
    ResponsePage<ResponseReturn> search(@RequestParam(defaultValue = "PENDING") ReturnStatus status,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(defaultValue = "0") @Min(0) int page) {
        return returnService.search(status, keyword, page);
    }

    @PostMapping("/{id}/approve")
    ResponseReturn approve(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long id) {
        return returnService.approve(id, staff);
    }

    @PostMapping("/{id}/reject")
    ResponseReturn reject(@AuthenticationPrincipal CurrentUser staff, @PathVariable Long id,
                          @Valid @RequestBody RequestRejectReturn form) {
        return returnService.reject(id, form.rejectReason(), staff);
    }
}
