package com.smartfurniture.dto.order;

import com.smartfurniture.dto.common.RequestItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Thông tin để nhân viên tính thử tiền cho đơn lập tại cửa hàng. */
public record RequestPreviewStoreOrder(
        @NotNull
        Long customerId,

        @NotEmpty
        List<@NotNull @Valid RequestItem> items,

        @NotNull
        @Valid
        RequestPreviewOrder order
) {
}
