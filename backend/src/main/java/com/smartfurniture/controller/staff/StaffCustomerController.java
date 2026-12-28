package com.smartfurniture.controller.staff;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.customer.RequestCreateCustomer;
import com.smartfurniture.dto.customer.ResponseCustomer;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.CustomerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Nhân viên tìm khách và tạo tài khoản cho khách tại cửa hàng. */
@RestController
@RequestMapping("/api/staff/customers")
@RequiredArgsConstructor
public class StaffCustomerController {

    private final CustomerService customerService;

    @GetMapping
    ResponsePage<ResponseCustomer> search(@RequestParam(required = false) String keyword,
                                          @RequestParam(defaultValue = "0") @Min(0) int page) {
        return customerService.search(keyword, page);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseCustomer create(@AuthenticationPrincipal CurrentUser user,
                            @Valid @RequestBody RequestCreateCustomer form) {
        return customerService.createByStaff(form, user);
    }
}
