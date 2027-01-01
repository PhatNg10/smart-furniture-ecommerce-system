package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.voucher.RequestCreateVoucher;
import com.smartfurniture.dto.voucher.ResponseVoucher;
import com.smartfurniture.dto.voucherpolicy.RequestCreateVoucherPolicy;
import com.smartfurniture.dto.voucherpolicy.ResponseVoucherPolicy;
import com.smartfurniture.entity.Campaign;
import com.smartfurniture.entity.Voucher;
import com.smartfurniture.entity.VoucherPolicy;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.CampaignRepository;
import com.smartfurniture.repository.VoucherPolicyRepository;
import com.smartfurniture.repository.VoucherRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Quản lý chính sách voucher và mã voucher. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VoucherService {

    private static final int PAGE_SIZE = 20;

    private final VoucherRepository voucherRepository;
    private final VoucherPolicyRepository voucherPolicyRepository;
    private final CampaignRepository campaignRepository;
    private final AuditLogService auditLogService;

    public List<ResponseVoucherPolicy> getPolicies() {
        return voucherPolicyRepository.findAll(Sort.by("id").descending()).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ResponseVoucherPolicy createPolicy(RequestCreateVoucherPolicy form) {
        VoucherPolicy policy = new VoucherPolicy();
        policy.setName(form.name());
        policy.setMinOrderValue(form.minOrderValue());
        policy.setMaxDiscountAmount(form.maxDiscountAmount());
        policy.setProductType(form.productType());
        return toResponse(voucherPolicyRepository.save(policy));
    }

    public ResponsePage<ResponseVoucher> getVouchers(int page) {
        return ResponsePage.from(voucherRepository
                .findAll(PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending())).map(this::toResponse));
    }

    @Transactional
    public ResponseVoucher createVoucher(RequestCreateVoucher form, CurrentUser admin) {
        if (voucherRepository.existsActive(form.code(), LocalDateTime.now(), 0)) {
            throw new ApiException(HttpStatus.CONFLICT, "code", "Mã này đang có voucher còn hạn, hãy tắt voucher đó hoặc nhập mã khác");
        }
        Voucher voucher = new Voucher();
        voucher.setCode(form.code());
        voucher.setPolicy(voucherPolicyRepository.findById(form.policyId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "policyId", "Không tìm thấy chính sách voucher")));
        if (form.campaignId() != null) {
            voucher.setCampaign(campaignRepository.findById(form.campaignId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "campaignId", "Không tìm thấy chiến dịch")));
        }
        voucher.setDiscountPercent(form.discountPercent());
        voucher.setStartAt(form.startAt());
        voucher.setEndAt(form.endAt());
        voucher.setUsageLimit(form.usageLimit());
        voucherRepository.save(voucher);
        auditLogService.write(AuditAction.CREATE_VOUCHER, admin, AuditLogService.VOUCHER,
                voucher.getId().longValue(), Map.of("code", form.code()));
        return toResponse(voucher);
    }

    /** Tắt mã voucher khi cần dừng sớm, hoặc bật lại. */
    @Transactional
    public ResponseVoucher setActive(Integer id, boolean active, CurrentUser admin) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy voucher"));
        LocalDateTime now = LocalDateTime.now();
        if (active && !voucher.getEndAt().isAfter(now)) {
            throw new ApiException(HttpStatus.CONFLICT, "Voucher đã hết hạn, hãy tạo voucher mới");
        }
        if (active && voucherRepository.existsActive(voucher.getCode(), now, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Mã này đang có voucher khác còn hạn, hãy tắt voucher đó trước");
        }
        voucher.setActive(active);
        auditLogService.write(AuditAction.UPDATE_VOUCHER, admin, AuditLogService.VOUCHER, id.longValue(),
                Map.of("active", active));
        return toResponse(voucher);
    }

    private ResponseVoucherPolicy toResponse(VoucherPolicy policy) {
        return new ResponseVoucherPolicy(policy.getId(), policy.getName(), policy.getMinOrderValue(),
                policy.getMaxDiscountAmount(), policy.getProductType());
    }

    private ResponseVoucher toResponse(Voucher voucher) {
        Campaign campaign = voucher.getCampaign();
        return new ResponseVoucher(voucher.getId(), voucher.getCode(), toResponse(voucher.getPolicy()),
                campaign == null ? null : campaign.getId(), campaign == null ? null : campaign.getName(),
                voucher.getDiscountPercent(), voucher.getStartAt(), voucher.getEndAt(), voucher.getUsageLimit(),
                voucher.getUsedCount(), voucher.isActive());
    }
}
