package com.smartfurniture.dto.eventlog;

import com.smartfurniture.entity.enums.EventName;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Hành vi của người xem trên website, do giao diện gửi về để làm báo cáo. */
public record RequestTrackEvent(
        // Mã do trình duyệt tự tạo, giúp nhận ra các hành vi của cùng một lượt truy cập
        @NotBlank
        @Size(max = 64)
        String sessionId,

        @NotNull
        EventName eventName,

        @NotBlank
        String pageUrl,

        Long productId,

        Integer packageId,

        String utmSource,

        String utmCampaign,

        // Trang web khách vừa rời để đến đây
        String referrer
) {

    @AssertTrue(message = "Lượt mua hàng do hệ thống tự ghi")
    public boolean isEventAllowed() {
        return eventName != EventName.PURCHASE;
    }
}
