package com.smartfurniture.service;

import com.smartfurniture.config.AppProperties;
import com.smartfurniture.dto.campaign.RequestCreateCampaign;
import com.smartfurniture.dto.campaign.ResponseCampaign;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Campaign;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.CampaignRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;

/** Quản lý chiến dịch quảng cáo và đường link theo dõi. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CampaignService {

    private static final int PAGE_SIZE = 20;

    private final CampaignRepository campaignRepository;
    private final ApartmentPackageRepository packageRepository;
    private final AppProperties properties;
    private final AuditLogService auditLogService;

    public ResponsePage<ResponseCampaign> getAll(int page) {
        return ResponsePage.from(campaignRepository
                .findAll(PageRequest.of(page, PAGE_SIZE, Sort.by("startDate", "id").descending()))
                .map(this::toResponse));
    }

    @Transactional
    public ResponseCampaign create(RequestCreateCampaign form, CurrentUser admin) {
        if (campaignRepository.existsByUtmCampaign(form.utmCampaign())) {
            throw new ApiException(HttpStatus.CONFLICT, "utmCampaign", "Mã chiến dịch đã có, hãy nhập mã khác");
        }
        Campaign campaign = new Campaign();
        campaign.setName(form.name());
        campaign.setChannel(form.channel());
        campaign.setUtmCampaign(form.utmCampaign());
        if (form.packageId() != null) {
            campaign.setApartmentPackage(packageRepository.findById(form.packageId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "packageId", "Không tìm thấy gói căn hộ")));
        }
        campaign.setStartDate(form.startDate());
        campaign.setEndDate(form.endDate());
        campaign.setBudget(form.budget());
        campaignRepository.save(campaign);
        auditLogService.write(AuditAction.CREATE_CAMPAIGN, admin, AuditLogService.CAMPAIGN,
                campaign.getId().longValue(), Map.of("utmCampaign", form.utmCampaign()));
        return toResponse(campaign);
    }

    private ResponseCampaign toResponse(Campaign campaign) {
        ApartmentPackage item = campaign.getApartmentPackage();
        return new ResponseCampaign(campaign.getId(), campaign.getName(), campaign.getChannel(),
                campaign.getUtmCampaign(), trackingUrl(campaign), item == null ? null : item.getId(),
                item == null ? null : item.getName(), campaign.getStartDate(), campaign.getEndDate(),
                campaign.getBudget());
    }

    // Chiến dịch của một gói thì dẫn thẳng đến trang gói đó, còn lại dẫn về trang chủ
    private String trackingUrl(Campaign campaign) {
        ApartmentPackage item = campaign.getApartmentPackage();
        String page = item == null ? "/" : "/packages/" + item.getSlug();
        return properties.frontendUrl() + page
                + "?utm_source=" + campaign.getChannel().name().toLowerCase(Locale.ROOT)
                + "&utm_campaign=" + campaign.getUtmCampaign();
    }
}
