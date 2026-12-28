package com.smartfurniture.dto.order;

import com.smartfurniture.dto.common.RequestItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Thông tin nhân viên nhập khi lập đơn tại cửa hàng cho khách. */
public record RequestCreateStoreOrder(
        @NotNull
        Long customerId,

        @NotEmpty
        List<@NotNull @Valid RequestItem> items,

        @NotNull
        @Valid
        RequestCreateOrder order
) {
}
