package com.smartfurniture.controller.customer;

import com.smartfurniture.dto.province.ResponseProvince;
import com.smartfurniture.dto.ward.ResponseWard;
import com.smartfurniture.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Danh mục địa chỉ để điền form giao hàng. */
@RestController
@RequestMapping("/api/provinces")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    List<ResponseProvince> getProvinces() {
        return addressService.getProvinces();
    }

    @GetMapping("/{code}/wards")
    List<ResponseWard> getWards(@PathVariable String code) {
        return addressService.getWards(code);
    }
}
