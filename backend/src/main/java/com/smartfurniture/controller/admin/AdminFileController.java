package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.common.ResponseUploadedFile;
import com.smartfurniture.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Quản trị viên tải ảnh và mô hình 3D lên trước khi lưu sản phẩm hoặc gói. */
@RestController
@RequestMapping("/api/admin/files")
@RequiredArgsConstructor
public class AdminFileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/images")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseUploadedFile uploadImage(@RequestPart MultipartFile file) {
        return new ResponseUploadedFile(fileStorageService.saveImage(file, "products"));
    }

    @PostMapping("/models")
    @ResponseStatus(HttpStatus.CREATED)
    ResponseUploadedFile uploadModel(@RequestPart MultipartFile file) {
        return new ResponseUploadedFile(fileStorageService.saveModel(file));
    }
}
