package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.common.RequestUpdateActive;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.salepackage.RequestCreateSalePackage;
import com.smartfurniture.dto.salepackage.ResponseSalePackage;
import com.smartfurniture.dto.saleproduct.RequestCreateSaleProduct;
import com.smartfurniture.dto.saleproduct.ResponseSaleProduct;
import com.smartfurniture.dto.voucher.RequestCreateVoucher;
import com.smartfurniture.dto.voucher.ResponseVoucher;
import com.smartfurniture.dto.voucherpolicy.RequestCreateVoucherPolicy;
import com.smartfurniture.dto.voucherpolicy.ResponseVoucherPolicy;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.SaleService;
import com.smartfurniture.service.VoucherService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Quản trị viên quản lý đợt giảm giá và voucher. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminPromotionController {

    private final SaleService saleService;
    private final VoucherService voucherService;

    @GetMapping("/product-sales")
    ResponsePage<ResponseSaleProduct> getProductSales(@RequestParam(defaultValue = "0") @Min(0) int page) {
        return saleService.getProductSales(page);
    }

    @PostMapping("/product-sales")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseSaleProduct createProductSale(@AuthenticationPrincipal CurrentUser admin,
                                          @Valid @RequestBody RequestCreateSaleProduct form) {
        return saleService.createProductSale(form, admin);
    }

    @PostMapping("/product-sales/{id}/stop")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopProductSale(@AuthenticationPrincipal CurrentUser admin, @PathVariable Integer id) {
        saleService.stopProductSale(id, admin);
    }

    @GetMapping("/package-sales")
    ResponsePage<ResponseSalePackage> getPackageSales(@RequestParam(defaultValue = "0") @Min(0) int page) {
        return saleService.getPackageSales(page);
    }

    @PostMapping("/package-sales")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseSalePackage createPackageSale(@AuthenticationPrincipal CurrentUser admin,
                                          @Valid @RequestBody RequestCreateSalePackage form) {
        return saleService.createPackageSale(form, admin);
    }

    @PostMapping("/package-sales/{id}/stop")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopPackageSale(@AuthenticationPrincipal CurrentUser admin, @PathVariable Integer id) {
        saleService.stopPackageSale(id, admin);
    }

    @GetMapping("/voucher-policies")
    List<ResponseVoucherPolicy> getVoucherPolicies() {
        return voucherService.getPolicies();
    }

    @PostMapping("/voucher-policies")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseVoucherPolicy createVoucherPolicy(@Valid @RequestBody RequestCreateVoucherPolicy form) {
        return voucherService.createPolicy(form);
    }

    @GetMapping("/vouchers")
    ResponsePage<ResponseVoucher> getVouchers(@RequestParam(defaultValue = "0") @Min(0) int page) {
        return voucherService.getVouchers(page);
    }

    @PostMapping("/vouchers")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseVoucher createVoucher(@AuthenticationPrincipal CurrentUser admin,
                                  @Valid @RequestBody RequestCreateVoucher form) {
        return voucherService.createVoucher(form, admin);
    }

    @PatchMapping("/vouchers/{id}/active")
    ResponseVoucher setVoucherActive(@AuthenticationPrincipal CurrentUser admin, @PathVariable Integer id,
                                     @Valid @RequestBody RequestUpdateActive form) {
        return voucherService.setActive(id, form.active(), admin);
    }
}
