package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.campaign.RequestCreateCampaign;
import com.smartfurniture.dto.campaign.ResponseCampaign;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.CampaignService;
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

/** Quản trị viên quản lý chiến dịch quảng cáo. */
@RestController
@RequestMapping("/api/admin/campaigns")
@RequiredArgsConstructor
public class AdminCampaignController {

    private final CampaignService campaignService;

    @GetMapping
    ResponsePage<ResponseCampaign> getAll(@RequestParam(defaultValue = "0") @Min(0) int page) {
        return campaignService.getAll(page);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseCampaign create(@AuthenticationPrincipal CurrentUser admin,
                            @Valid @RequestBody RequestCreateCampaign form) {
        return campaignService.create(form, admin);
    }
}
