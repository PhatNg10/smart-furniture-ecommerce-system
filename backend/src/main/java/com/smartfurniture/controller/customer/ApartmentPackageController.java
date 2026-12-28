package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.apartmentpackage.ResponseApartmentPackageDetail;
import com.smartfurniture.dto.apartmentpackage.ResponseApartmentPackageSummary;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.service.ApartmentPackageService;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Khách xem gói căn hộ mẫu, không cần đăng nhập. */
@RestController
@RequestMapping("/api/packages")
@RequiredArgsConstructor
public class ApartmentPackageController {

    private final ApartmentPackageService apartmentPackageService;

    @GetMapping
    ResponsePage<ResponseApartmentPackageSummary> getAll(@RequestParam(required = false) ApartmentType type,
                                                         @RequestParam(defaultValue = "0") @Min(0) int page) {
        return apartmentPackageService.getAll(type, page);
    }

    @GetMapping("/{slug}")
    ResponseApartmentPackageDetail getDetail(@PathVariable String slug) {
        return apartmentPackageService.getDetail(slug);
    }
}
