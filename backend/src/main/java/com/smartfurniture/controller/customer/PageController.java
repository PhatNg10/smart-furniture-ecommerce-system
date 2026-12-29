package com.smartfurniture.controller.customer;

import com.smartfurniture.service.PageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Các trang có đường dẫn dễ đọc, robots.txt và sitemap.xml cho công cụ tìm kiếm. */
@RestController
@RequiredArgsConstructor
public class PageController {

    private final PageService pageService;

    @GetMapping("/products/{slug}")
    ResponseEntity<String> openProduct(@PathVariable String slug) {
        return pageService.openProduct(slug);
    }

    @GetMapping("/packages/{slug}")
    ResponseEntity<String> openPackage(@PathVariable String slug) {
        return pageService.openPackage(slug);
    }

    // Mã QR trên hóa đơn dẫn đến đây, trang tự lấy mã trên đường dẫn để gọi API kiểm tra
    @GetMapping("/invoices/{verifyCode}")
    ResponseEntity<String> openInvoice(@PathVariable String verifyCode) {
        return pageService.openInvoiceCheck();
    }

    @GetMapping(path = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    String getRobots() {
        return pageService.createRobots();
    }

    @GetMapping(path = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    String getSitemap() {
        return pageService.createSitemap();
    }
}
