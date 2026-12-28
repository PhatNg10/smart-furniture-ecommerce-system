package com.smartfurniture.service;

import com.smartfurniture.dto.province.ResponseProvince;
import com.smartfurniture.dto.ward.ResponseWard;
import com.smartfurniture.repository.ProvinceRepository;
import com.smartfurniture.repository.WardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** Danh mục tỉnh, thành phố và phường, xã để nhập địa chỉ giao. */
@Service
@RequiredArgsConstructor
public class AddressService {

    private final ProvinceRepository provinceRepository;
    private final WardRepository wardRepository;

    public List<ResponseProvince> getProvinces() {
        return provinceRepository.findAllByOrderByName().stream()
                .map(province -> new ResponseProvince(province.getCode(), province.getName())).toList();
    }

    public List<ResponseWard> getWards(String provinceCode) {
        return wardRepository.findByProvinceCodeOrderByName(provinceCode).stream()
                .map(ward -> new ResponseWard(ward.getCode(), ward.getName())).toList();
    }
}
