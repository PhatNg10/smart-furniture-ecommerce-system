package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.salepackage.RequestCreateSalePackage;
import com.smartfurniture.dto.salepackage.ResponseSalePackage;
import com.smartfurniture.dto.saleproduct.RequestCreateSaleProduct;
import com.smartfurniture.dto.saleproduct.ResponseSaleProduct;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.SalePackage;
import com.smartfurniture.entity.SaleProduct;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.repository.SalePackageRepository;
import com.smartfurniture.repository.SaleProductRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/** Quản lý các đợt giảm giá của sản phẩm và gói căn hộ. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SaleService {

    private static final int PAGE_SIZE = 20;
    private static final Sort NEWEST = Sort.by("startAt", "id").descending();

    private final SaleProductRepository saleProductRepository;
    private final SalePackageRepository salePackageRepository;
    private final ProductRepository productRepository;
    private final ApartmentPackageRepository packageRepository;
    private final AuditLogService auditLogService;

    public ResponsePage<ResponseSaleProduct> getProductSales(int page) {
        return ResponsePage.from(saleProductRepository.findAll(PageRequest.of(page, PAGE_SIZE, NEWEST))
                .map(this::toResponse));
    }

    public ResponsePage<ResponseSalePackage> getPackageSales(int page) {
        return ResponsePage.from(salePackageRepository.findAll(PageRequest.of(page, PAGE_SIZE, NEWEST))
                .map(this::toResponse));
    }

    @Transactional
    public ResponseSaleProduct createProductSale(RequestCreateSaleProduct form, CurrentUser admin) {
        Product product = productRepository.findById(form.productId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        if (saleProductRepository.existsOverlap(form.productId(), form.startAt(), form.endAt())) {
            throw overlap();
        }
        SaleProduct sale = new SaleProduct();
        sale.setProduct(product);
        sale.setDiscountPercent(form.discountPercent());
        sale.setStartAt(form.startAt());
        sale.setEndAt(form.endAt());
        saleProductRepository.save(sale);
        auditLogService.write(AuditAction.CREATE_SALE, admin, AuditLogService.PRODUCT, product.getId(),
                Map.of("discountPercent", form.discountPercent()));
        return toResponse(sale);
    }

    @Transactional
    public ResponseSalePackage createPackageSale(RequestCreateSalePackage form, CurrentUser admin) {
        ApartmentPackage item = packageRepository.findById(form.packageId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy gói căn hộ"));
        if (salePackageRepository.existsOverlap(form.packageId(), form.startAt(), form.endAt())) {
            throw overlap();
        }
        SalePackage sale = new SalePackage();
        sale.setApartmentPackage(item);
        sale.setDiscountPercent(form.discountPercent());
        sale.setStartAt(form.startAt());
        sale.setEndAt(form.endAt());
        salePackageRepository.save(sale);
        auditLogService.write(AuditAction.CREATE_SALE, admin, AuditLogService.PACKAGE, item.getId().longValue(),
                Map.of("discountPercent", form.discountPercent()));
        return toResponse(sale);
    }

    /** Dừng đợt giảm giá: chưa bắt đầu thì xóa, đang chạy thì kết thúc ngay. */
    @Transactional
    public void stopProductSale(Integer id, CurrentUser admin) {
        SaleProduct sale = saleProductRepository.findById(id).orElseThrow(this::notFound);
        // MySQL làm tròn đến giây gần nhất, nên bỏ phần lẻ để giờ kết thúc không bị đẩy tới sau
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        if (sale.getStartAt().isAfter(now)) {
            saleProductRepository.delete(sale);
        } else if (sale.getEndAt().isAfter(now)) {
            sale.setEndAt(now);
        }
        auditLogService.write(AuditAction.STOP_SALE, admin, AuditLogService.PRODUCT, sale.getProduct().getId(), null);
    }

    @Transactional
    public void stopPackageSale(Integer id, CurrentUser admin) {
        SalePackage sale = salePackageRepository.findById(id).orElseThrow(this::notFound);
        // MySQL làm tròn đến giây gần nhất, nên bỏ phần lẻ để giờ kết thúc không bị đẩy tới sau
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        if (sale.getStartAt().isAfter(now)) {
            salePackageRepository.delete(sale);
        } else if (sale.getEndAt().isAfter(now)) {
            sale.setEndAt(now);
        }
        auditLogService.write(AuditAction.STOP_SALE, admin, AuditLogService.PACKAGE,
                sale.getApartmentPackage().getId().longValue(), null);
    }

    private ApiException overlap() {
        return new ApiException(HttpStatus.CONFLICT, "Đã có đợt giảm giá khác trong khoảng thời gian này");
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đợt giảm giá");
    }

    private ResponseSaleProduct toResponse(SaleProduct sale) {
        Product product = sale.getProduct();
        return new ResponseSaleProduct(sale.getId(), product.getId(), product.getName(), product.getPrice(),
                sale.getDiscountPercent(), sale.getStartAt(), sale.getEndAt());
    }

    private ResponseSalePackage toResponse(SalePackage sale) {
        ApartmentPackage item = sale.getApartmentPackage();
        return new ResponseSalePackage(sale.getId(), item.getId(), item.getName(), item.getPackagePrice(),
                sale.getDiscountPercent(), sale.getStartAt(), sale.getEndAt());
    }
}
