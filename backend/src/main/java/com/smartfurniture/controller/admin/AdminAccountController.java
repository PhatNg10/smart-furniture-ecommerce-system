package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.common.RequestUpdateActive;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.customer.ResponseCustomer;
import com.smartfurniture.dto.staff.RequestCreateStaff;
import com.smartfurniture.dto.staff.RequestSetStaffPassword;
import com.smartfurniture.dto.staff.RequestUpdateStaff;
import com.smartfurniture.dto.staff.ResponseStaff;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.CustomerService;
import com.smartfurniture.service.StaffService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Quản trị viên quản lý tài khoản nhân viên, khóa và mở khóa tài khoản khách. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAccountController {

    private final StaffService staffService;
    private final CustomerService customerService;

    @GetMapping("/staff")
    ResponsePage<ResponseStaff> getStaff(@RequestParam(defaultValue = "0") @Min(0) int page) {
        return staffService.getAll(page);
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseStaff createStaff(@AuthenticationPrincipal CurrentUser admin,
                              @Valid @RequestBody RequestCreateStaff form) {
        return staffService.create(form, admin);
    }

    @PutMapping("/staff/{id}")
    ResponseStaff updateStaff(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                              @Valid @RequestBody RequestUpdateStaff form) {
        return staffService.update(id, form, admin);
    }

    @PatchMapping("/staff/{id}/active")
    ResponseStaff setStaffActive(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                                 @Valid @RequestBody RequestUpdateActive form) {
        return staffService.setActive(id, form.active(), admin);
    }

    @PutMapping("/staff/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void setStaffPassword(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                          @Valid @RequestBody RequestSetStaffPassword form) {
        staffService.setPassword(id, form.password(), admin);
    }

    @PatchMapping("/customers/{id}/active")
    ResponseCustomer setCustomerActive(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                                       @Valid @RequestBody RequestUpdateActive form) {
        return customerService.setActive(id, form.active(), admin);
    }
}
