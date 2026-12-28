package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.customer.RequestUpdateProfile;
import com.smartfurniture.dto.customer.ResponseProfile;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Khách xem và sửa hồ sơ của mình. */
@RestController
@RequestMapping("/api/customer/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final CustomerService customerService;

    @GetMapping
    ResponseProfile getProfile(@AuthenticationPrincipal CurrentUser user) {
        return customerService.getProfile(user.id());
    }

    @PatchMapping
    ResponseProfile updateProfile(@AuthenticationPrincipal CurrentUser user,
                                  @Valid @RequestBody RequestUpdateProfile form) {
        return customerService.updateProfile(user.id(), form);
    }
}
