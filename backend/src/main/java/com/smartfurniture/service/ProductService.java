package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.product.ProductSort;
import com.smartfurniture.dto.product.RequestCreateProduct;
import com.smartfurniture.dto.product.RequestSearchProduct;
import com.smartfurniture.dto.product.RequestUpdateProduct;
import com.smartfurniture.dto.product.ResponseAdminProduct;
import com.smartfurniture.dto.product.ResponseProductDetail;
import com.smartfurniture.dto.product.ResponseProductSummary;
import com.smartfurniture.dto.roomplan.ResponseRoomPlanProduct;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.ProductImage;
import com.smartfurniture.entity.enums.ProductType;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Xem, tìm và quản lý sản phẩm, kho. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private static final int PAGE_SIZE = 20;

    private final ProductRepository productRepository;
    private final PriceService priceService;
    private final ReviewService reviewService;
    private final FileStorageService fileStorageService;
    private final SlugService slugService;
    private final AuditLogService auditLogService;

    public ResponsePage<ResponseProductSummary> search(RequestSearchProduct filter, ProductSort sort, int page) {
        Page<Product> products = productRepository.search(clean(filter), PageRequest.of(page, PAGE_SIZE, sort.toSort()));
        Map<Long, Integer> discounts = findDiscounts(products.getContent());
        return ResponsePage.from(products.map(product -> toSummary(product, discounts)));
    }

    public List<ResponseProductSummary> toSummaries(List<Product> products) {
        Map<Long, Integer> discounts = findDiscounts(products);
        return products.stream().map(product -> toSummary(product, discounts)).toList();
    }

    /** Sản phẩm để khách kéo vào phòng khi xếp thử. */
    public ResponsePage<ResponseRoomPlanProduct> searchForRoomPlan(RequestSearchProduct filter, int page) {
        Page<Product> products = productRepository.search(clean(filter),
                PageRequest.of(page, PAGE_SIZE, ProductSort.NEWEST.toSort()));
        Map<Long, Integer> discounts = findDiscounts(products.getContent());
        return ResponsePage.from(products.map(product -> new ResponseRoomPlanProduct(product.getId(),
                product.getName(), product.getSlug(), product.getType(),
                priceService.salePrice(product.getPrice(), discounts.getOrDefault(product.getId(), 0)),
                product.getLengthCm(), product.getWidthCm(), product.getHeightCm(),
                product.getModelUrl(), firstImage(product), product.getStockQty())));
    }

    public ResponseProductDetail getDetail(String slug) {
        Product product = productRepository.findBySlugAndActiveTrue(slug).orElseThrow(this::notFound);
        int discount = findDiscounts(List.of(product)).getOrDefault(product.getId(), 0);
        return new ResponseProductDetail(product.getId(), product.getName(), product.getSlug(), product.getType(),
                product.getPrice(), discount, priceService.salePrice(product.getPrice(), discount),
                product.getLengthCm(), product.getWidthCm(), product.getHeightCm(), product.getMaterial(),
                product.getColor(), product.getDescription(), product.getModelUrl(), imageUrls(product),
                product.getStockQty() > 0, product.getStockQty(), product.isRequiresDeposit(), reviewService.getSummary(product.getId()));
    }

    public ResponsePage<ResponseAdminProduct> searchForAdmin(String keyword, ProductType type, Boolean active, int page) {
        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending());
        return ResponsePage.from(productRepository.searchForAdmin(blankToNull(keyword), type, active, pageRequest)
                .map(this::toAdmin));
    }

    public ResponseAdminProduct getForAdmin(Long id) {
        return toAdmin(find(id));
    }

    @Transactional
    public ResponseAdminProduct create(RequestCreateProduct form, CurrentUser admin) {
        checkFiles(form.imageUrls(), form.modelUrl());
        Product product = new Product();
        product.setName(form.name());
        product.setSlug(slugService.create(form.name(), productRepository::existsBySlug));
        product.setType(form.type());
        product.setPrice(form.price());
        product.setLengthCm(form.lengthCm());
        product.setWidthCm(form.widthCm());
        product.setHeightCm(form.heightCm());
        product.setMaterial(form.material());
        product.setColor(form.color());
        product.setDescription(form.description());
        product.setModelUrl(form.modelUrl());
        product.setStockQty(form.stockQty());
        product.setRequiresDeposit(form.requiresDeposit());
        setImages(product, form.imageUrls());
        productRepository.save(product);
        auditLogService.write(AuditAction.CREATE_PRODUCT, admin, AuditLogService.PRODUCT, product.getId(), null);
        return toAdmin(product);
    }

    /** Sửa sản phẩm. Đường dẫn giữ nguyên dù đổi tên, để link đã chia sẻ không bị hỏng. */
    @Transactional
    public ResponseAdminProduct update(Long id, RequestUpdateProduct form, CurrentUser admin) {
        checkFiles(form.imageUrls(), form.modelUrl());
        Product product = productRepository.findByIdForUpdate(id).orElseThrow(this::notFound);
        Map<String, Object> detail = Map.of("oldPrice", product.getPrice(), "newPrice", form.price());
        product.setName(form.name());
        product.setType(form.type());
        product.setPrice(form.price());
        product.setLengthCm(form.lengthCm());
        product.setWidthCm(form.widthCm());
        product.setHeightCm(form.heightCm());
        product.setMaterial(form.material());
        product.setColor(form.color());
        product.setDescription(form.description());
        product.setModelUrl(form.modelUrl());
        product.setRequiresDeposit(form.requiresDeposit());
        setImages(product, form.imageUrls());
        auditLogService.write(AuditAction.UPDATE_PRODUCT, admin, AuditLogService.PRODUCT, id, detail);
        return toAdmin(product);
    }

    @Transactional
    public ResponseAdminProduct changeStock(Long id, int change, CurrentUser admin) {
        find(id);
        if (productRepository.changeStock(id, change) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "change", "Tồn kho không đủ để bớt");
        }
        auditLogService.write(AuditAction.CHANGE_STOCK, admin, AuditLogService.PRODUCT, id, Map.of("change", change));
        return toAdmin(find(id));
    }

    /** Ngừng bán hoặc bán lại. */
    @Transactional
    public ResponseAdminProduct setActive(Long id, boolean active, CurrentUser admin) {
        Product product = find(id);
        product.setActive(active);
        auditLogService.write(AuditAction.UPDATE_PRODUCT, admin, AuditLogService.PRODUCT, id, Map.of("active", active));
        return toAdmin(product);
    }

    static String firstImage(Product product) {
        return product.getImages().isEmpty() ? null : product.getImages().getFirst().getUrl();
    }

    private Map<Long, Integer> findDiscounts(Collection<Product> products) {
        return priceService.findProductDiscounts(products.stream().map(Product::getId).toList());
    }

    private Product find(Long id) {
        return productRepository.findById(id).orElseThrow(this::notFound);
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
    }

    private void checkFiles(List<String> imageUrls, String modelUrl) {
        if (new HashSet<>(imageUrls).size() != imageUrls.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "imageUrls", "Có ảnh bị chọn hai lần");
        }
        if (!imageUrls.stream().allMatch(fileStorageService::exists)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "imageUrls", "Có ảnh chưa được tải lên");
        }
        if (modelUrl != null && !fileStorageService.exists(modelUrl)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "modelUrl", "Mô hình 3D chưa được tải lên");
        }
    }

    private void setImages(Product product, List<String> urls) {
        product.getImages().clear();
        for (int i = 0; i < urls.size(); i++) {
            ProductImage image = new ProductImage();
            image.setProduct(product);
            image.setUrl(urls.get(i));
            image.setSortOrder(i);
            product.getImages().add(image);
        }
    }

    private List<String> imageUrls(Product product) {
        return product.getImages().stream().map(ProductImage::getUrl).toList();
    }

    private ResponseProductSummary toSummary(Product product, Map<Long, Integer> discounts) {
        int discount = discounts.getOrDefault(product.getId(), 0);
        return new ResponseProductSummary(product.getId(), product.getName(), product.getSlug(), product.getType(),
                product.getPrice(), discount, priceService.salePrice(product.getPrice(), discount),
                firstImage(product), product.getStockQty() > 0, product.getStockQty());
    }

    private ResponseAdminProduct toAdmin(Product product) {
        return new ResponseAdminProduct(product.getId(), product.getName(), product.getSlug(), product.getType(),
                product.getPrice(), product.getLengthCm(), product.getWidthCm(), product.getHeightCm(),
                product.getMaterial(), product.getColor(), product.getDescription(), product.getModelUrl(),
                imageUrls(product), product.getStockQty(), product.isRequiresDeposit(), product.isActive(),
                product.getCreatedAt());
    }

    // Ô tìm kiếm để trống thì trình duyệt vẫn gửi chuỗi rỗng, đổi thành null để không lọc theo ô đó
    private RequestSearchProduct clean(RequestSearchProduct filter) {
        return new RequestSearchProduct(blankToNull(filter.keyword()), filter.type(), filter.minPrice(),
                filter.maxPrice(), filter.maxLengthCm(), filter.maxWidthCm(), filter.maxHeightCm(),
                blankToNull(filter.material()), blankToNull(filter.color()));
    }

    static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
