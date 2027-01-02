package com.smartfurniture.dto.voucher;

import com.smartfurniture.dto.common.InputRules;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDateTime;

/** Thông tin quản trị viên nhập khi tạo mã voucher. */
public record RequestCreateVoucher(
        @NotNull
        @Pattern(regexp = InputRules.VOUCHER_CODE, message = InputRules.VOUCHER_CODE_MESSAGE)
        String code,

        @NotNull
        Integer policyId,

        // Để trống nếu mã không thuộc chiến dịch nào
        Integer campaignId,

        @NotNull
        @Min(1)
        @Max(95)
        Integer discountPercent,

        @NotNull
        LocalDateTime startAt,

        @NotNull
        @Future
        LocalDateTime endAt,

        @NotNull
        @Min(1)
        Integer usageLimit
) {

    @AssertTrue(message = "Thời điểm kết thúc phải sau thời điểm bắt đầu")
    public boolean isEndAfterStart() {
        return startAt == null || endAt == null || endAt.isAfter(startAt);
    }
}
