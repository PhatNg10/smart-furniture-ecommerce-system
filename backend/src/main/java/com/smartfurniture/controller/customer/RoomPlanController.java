package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.cart.ResponseCart;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.product.RequestSearchProduct;
import com.smartfurniture.dto.roomplan.RequestAddRoomToCart;
import com.smartfurniture.dto.roomplan.ResponseRoomPlanProduct;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.CartService;
import com.smartfurniture.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Khách xếp thử đồ vào phòng rồi thêm tất cả vào giỏ. */
@RestController
@RequestMapping("/api/customer/room-plan")
@RequiredArgsConstructor
public class RoomPlanController {

    private final ProductService productService;
    private final CartService cartService;

    @GetMapping("/products")
    ResponsePage<ResponseRoomPlanProduct> searchProducts(@Valid @ModelAttribute RequestSearchProduct filter,
                                                         @RequestParam(defaultValue = "0") @Min(0) int page) {
        return productService.searchForRoomPlan(filter, page);
    }

    @PostMapping("/cart")
    ResponseCart addToCart(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody RequestAddRoomToCart form) {
        return cartService.putRoomPlan(user.id(), form.items());
    }
}
