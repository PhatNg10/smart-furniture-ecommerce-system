package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.common.RequestUpdateActive;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.product.RequestChangeStock;
import com.smartfurniture.dto.product.RequestCreateProduct;
import com.smartfurniture.dto.product.RequestUpdateProduct;
import com.smartfurniture.dto.product.ResponseAdminProduct;
import com.smartfurniture.entity.enums.ProductType;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Quản trị viên quản lý sản phẩm và kho. */
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @GetMapping
    ResponsePage<ResponseAdminProduct> search(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) ProductType type,
                                              @RequestParam(required = false) Boolean active,
                                              @RequestParam(defaultValue = "0") @Min(0) int page) {
        return productService.searchForAdmin(keyword, type, active, page);
    }

    @GetMapping("/{id}")
    ResponseAdminProduct getDetail(@PathVariable Long id) {
        return productService.getForAdmin(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseAdminProduct create(@AuthenticationPrincipal CurrentUser admin,
                                @Valid @RequestBody RequestCreateProduct form) {
        return productService.create(form, admin);
    }

    @PutMapping("/{id}")
    ResponseAdminProduct update(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                                @Valid @RequestBody RequestUpdateProduct form) {
        return productService.update(id, form, admin);
    }

    @PostMapping("/{id}/stock")
    ResponseAdminProduct changeStock(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                                     @Valid @RequestBody RequestChangeStock form) {
        return productService.changeStock(id, form.change(), admin);
    }

    @PatchMapping("/{id}/active")
    ResponseAdminProduct setActive(@AuthenticationPrincipal CurrentUser admin, @PathVariable Long id,
                                   @Valid @RequestBody RequestUpdateActive form) {
        return productService.setActive(id, form.active(), admin);
    }
}
