package com.smartfurniture.dto.roomplan;

import com.smartfurniture.dto.common.RequestItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Yêu cầu thêm toàn bộ đồ đang xếp trong phòng vào giỏ hàng. */
public record RequestAddRoomToCart(
        @NotEmpty
        List<@NotNull @Valid RequestItem> items
) {
}
