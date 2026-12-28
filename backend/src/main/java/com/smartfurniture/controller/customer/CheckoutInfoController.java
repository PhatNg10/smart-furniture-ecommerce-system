package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.common.ResponseOption;
import com.smartfurniture.dto.installslot.ResponseAvailableDate;
import com.smartfurniture.entity.enums.CancelReason;
import com.smartfurniture.entity.enums.ReturnReason;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.UserRole;
import com.smartfurniture.service.InstallSlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

/** Các thông tin để điền form đặt hàng, hủy đơn và hoàn trả. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CheckoutInfoController {

    private final InstallSlotService installSlotService;

    @GetMapping("/install-dates")
    List<ResponseAvailableDate> getInstallDates() {
        return installSlotService.getAvailableDates();
    }

    // Lý do không liên lạc được với khách chỉ nhân viên và quản trị viên mới thấy
    @GetMapping("/cancel-reasons")
    List<ResponseOption> getCancelReasons(@AuthenticationPrincipal CurrentUser user) {
        boolean isStaff = user != null && user.role() != UserRole.CUSTOMER;
        return Arrays.stream(CancelReason.values())
                .filter(reason -> isStaff || reason != CancelReason.UNREACHABLE)
                .map(reason -> new ResponseOption(reason.name(), reason.getLabel())).toList();
    }

    @GetMapping("/return-reasons")
    List<ResponseOption> getReturnReasons() {
        return Arrays.stream(ReturnReason.values())
                .map(reason -> new ResponseOption(reason.name(), reason.getLabel())).toList();
    }
}
