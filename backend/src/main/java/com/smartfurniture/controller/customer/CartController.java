package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.cart.RequestUpdateCartItem;
import com.smartfurniture.dto.cart.ResponseCart;
import com.smartfurniture.dto.common.RequestItem;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Giỏ hàng của khách. */
@RestController
@RequestMapping("/api/customer/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    ResponseCart get(@AuthenticationPrincipal CurrentUser user) {
        return cartService.get(user.id());
    }

    @PostMapping("/items")
    ResponseCart add(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody RequestItem form) {
        return cartService.add(user.id(), List.of(form));
    }

    @PatchMapping("/items/{itemId}")
    ResponseCart updateQuantity(@AuthenticationPrincipal CurrentUser user, @PathVariable Long itemId,
                                @Valid @RequestBody RequestUpdateCartItem form) {
        return cartService.updateQuantity(user.id(), itemId, form.quantity());
    }

    @DeleteMapping("/items/{itemId}")
    ResponseCart removeItem(@AuthenticationPrincipal CurrentUser user, @PathVariable Long itemId) {
        return cartService.removeItem(user.id(), itemId);
    }
}
