package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.apartmentpackage.RequestSaveApartmentPackage;
import com.smartfurniture.dto.apartmentpackage.RequestSavePackageRooms;
import com.smartfurniture.dto.apartmentpackage.ResponseAdminApartmentPackage;
import com.smartfurniture.dto.common.RequestUpdateActive;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.service.ApartmentPackageService;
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

/** Quản trị viên quản lý gói căn hộ mẫu. */
@RestController
@RequestMapping("/api/admin/packages")
@RequiredArgsConstructor
public class AdminPackageController {

    private final ApartmentPackageService apartmentPackageService;

    @GetMapping
    ResponsePage<ResponseAdminApartmentPackage> getAll(@RequestParam(defaultValue = "0") @Min(0) int page) {
        return apartmentPackageService.getAllForAdmin(page);
    }

    @GetMapping("/{id}")
    ResponseAdminApartmentPackage getDetail(@PathVariable Integer id) {
        return apartmentPackageService.getDetailForAdmin(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ResponseAdminApartmentPackage create(@AuthenticationPrincipal CurrentUser admin,
                                         @Valid @RequestBody RequestSaveApartmentPackage form) {
        return apartmentPackageService.create(form, admin);
    }

    @PutMapping("/{id}")
    ResponseAdminApartmentPackage update(@AuthenticationPrincipal CurrentUser admin, @PathVariable Integer id,
                                         @Valid @RequestBody RequestSaveApartmentPackage form) {
        return apartmentPackageService.update(id, form, admin);
    }

    @PutMapping("/{id}/rooms")
    ResponseAdminApartmentPackage saveRooms(@AuthenticationPrincipal CurrentUser admin, @PathVariable Integer id,
                                            @Valid @RequestBody RequestSavePackageRooms form) {
        return apartmentPackageService.saveRooms(id, form, admin);
    }

    @PatchMapping("/{id}/active")
    ResponseAdminApartmentPackage setActive(@AuthenticationPrincipal CurrentUser admin, @PathVariable Integer id,
                                            @Valid @RequestBody RequestUpdateActive form) {
        return apartmentPackageService.setActive(id, form.active(), admin);
    }
}
