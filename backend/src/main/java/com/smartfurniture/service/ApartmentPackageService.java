package com.smartfurniture.service;

import com.smartfurniture.dto.apartmentpackage.RequestPackageRoom;
import com.smartfurniture.dto.apartmentpackage.RequestSaveApartmentPackage;
import com.smartfurniture.dto.apartmentpackage.RequestSavePackageRooms;
import com.smartfurniture.dto.apartmentpackage.ResponseAdminApartmentPackage;
import com.smartfurniture.dto.apartmentpackage.ResponseApartmentPackageDetail;
import com.smartfurniture.dto.apartmentpackage.ResponseApartmentPackageSummary;
import com.smartfurniture.dto.apartmentpackage.ResponsePackageRoom;
import com.smartfurniture.dto.apartmentpackage.ResponseRoomItem;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.PackageRoom;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.RoomItem;
import com.smartfurniture.entity.RoomPlacement;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Xem và quản lý gói căn hộ mẫu. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ApartmentPackageService {

    private static final int PAGE_SIZE = 20;

    private final ApartmentPackageRepository packageRepository;
    private final ProductRepository productRepository;
    private final PriceService priceService;
    private final FileStorageService fileStorageService;
    private final SlugService slugService;
    private final AuditLogService auditLogService;

    public ResponsePage<ResponseApartmentPackageSummary> getAll(ApartmentType type, int page) {
        PageRequest pageRequest = PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending());
        Page<ApartmentPackage> packages = type == null
                ? packageRepository.findByActiveTrue(pageRequest)
                : packageRepository.findByActiveTrueAndApartmentType(type, pageRequest);
        Map<Integer, Integer> discounts = priceService.findPackageDiscounts(
                packages.getContent().stream().map(ApartmentPackage::getId).toList());
        return ResponsePage.from(packages.map(item -> {
            int discount = discounts.getOrDefault(item.getId(), 0);
            return new ResponseApartmentPackageSummary(item.getId(), item.getName(), item.getSlug(),
                    item.getApartmentType(), item.getAreaM2(), item.getPackagePrice(), discount,
                    priceService.salePrice(item.getPackagePrice(), discount), item.getImageUrl());
        }));
    }

    public ResponseApartmentPackageDetail getDetail(String slug) {
        ApartmentPackage item = packageRepository.findBySlugAndActiveTrue(slug).orElseThrow(this::notFound);
        int discount = priceService.findPackageDiscounts(List.of(item.getId())).getOrDefault(item.getId(), 0);
        return new ResponseApartmentPackageDetail(item.getId(), item.getName(), item.getSlug(),
                item.getApartmentType(), item.getAreaM2(), item.getPackagePrice(), discount,
                priceService.salePrice(item.getPackagePrice(), discount), item.getDescription(), item.getImageUrl(),
                stockQty(item) > 0, stockQty(item), toRooms(item));
    }

    public ResponsePage<ResponseAdminApartmentPackage> getAllForAdmin(int page) {
        return ResponsePage.from(packageRepository
                .findAll(PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending())).map(this::toAdmin));
    }

    public ResponseAdminApartmentPackage getDetailForAdmin(Integer id) {
        return toAdmin(find(id));
    }

    @Transactional
    public ResponseAdminApartmentPackage create(RequestSaveApartmentPackage form, CurrentUser admin) {
        ApartmentPackage item = new ApartmentPackage();
        item.setSlug(slugService.create(form.name(), packageRepository::existsBySlug));
        fill(item, form);
        // Gói mới chưa có phòng nào nên chưa bán
        item.setActive(false);
        packageRepository.save(item);
        auditLogService.write(AuditAction.CREATE_PACKAGE, admin, AuditLogService.PACKAGE, item.getId().longValue(), null);
        return toAdmin(item);
    }

    @Transactional
    public ResponseAdminApartmentPackage update(Integer id, RequestSaveApartmentPackage form, CurrentUser admin) {
        ApartmentPackage item = packageRepository.findByIdForUpdate(id).orElseThrow(this::notFound);
        Map<String, Object> detail = Map.of("oldPrice", item.getPackagePrice(), "newPrice", form.packagePrice());
        fill(item, form);
        packageRepository.flush();
        auditLogService.write(AuditAction.UPDATE_PACKAGE, admin, AuditLogService.PACKAGE, id.longValue(), detail);
        return toAdmin(item);
    }

    /** Lưu các phòng, đồ trong phòng và vị trí từng món. Khách mở phòng mẫu sẽ thấy đúng cách sắp này. */
    @Transactional
    public ResponseAdminApartmentPackage saveRooms(Integer id, RequestSavePackageRooms form, CurrentUser admin) {
        ApartmentPackage item = packageRepository.findByIdForUpdate(id).orElseThrow(this::notFound);
        Set<Integer> keptIds = form.rooms().stream().map(RequestPackageRoom::id).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        item.getRooms().removeIf(room -> !keptIds.contains(room.getId()));
        for (RequestPackageRoom roomForm : form.rooms()) {
            fillRoom(findOrAddRoom(item, roomForm.id()), roomForm);
        }
        packageRepository.flush();
        auditLogService.write(AuditAction.UPDATE_PACKAGE, admin, AuditLogService.PACKAGE, id.longValue(),
                Map.of("roomCount", form.rooms().size()));
        return toAdmin(item);
    }

    /** Ngừng bán hoặc bán lại. */
    @Transactional
    public ResponseAdminApartmentPackage setActive(Integer id, boolean active, CurrentUser admin) {
        ApartmentPackage item = find(id);
        if (active && item.getRooms().isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Gói chưa có phòng nào, hãy sắp phòng trước khi bán");
        }
        item.setActive(active);
        auditLogService.write(AuditAction.UPDATE_PACKAGE, admin, AuditLogService.PACKAGE, id.longValue(),
                Map.of("active", active));
        return toAdmin(item);
    }

    /** Tổng số lượng từng sản phẩm trong một gói, gộp từ mọi phòng. */
    static Map<Long, Integer> countProducts(ApartmentPackage item) {
        Map<Long, Integer> quantities = new TreeMap<>();
        for (PackageRoom room : item.getRooms()) {
            for (RoomItem roomItem : room.getItems()) {
                quantities.merge(roomItem.getProduct().getId(), roomItem.getQuantity(), Integer::sum);
            }
        }
        return quantities;
    }

    /** Số gói còn bán được, tính theo sản phẩm còn ít nhất so với số lượng cần cho một gói. */
    static int stockQty(ApartmentPackage item) {
        Map<Long, Integer> quantities = countProducts(item);
        return item.getRooms().stream()
                .flatMap(room -> room.getItems().stream())
                .map(RoomItem::getProduct)
                .mapToInt(product -> product.getStockQty() / quantities.get(product.getId()))
                .min().orElse(0);
    }

    private void fill(ApartmentPackage item, RequestSaveApartmentPackage form) {
        if (!fileStorageService.exists(form.imageUrl())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "imageUrl", "Ảnh chưa được tải lên");
        }
        item.setName(form.name());
        item.setApartmentType(form.apartmentType());
        item.setAreaM2(form.areaM2());
        item.setPackagePrice(form.packagePrice());
        item.setDescription(form.description());
        item.setImageUrl(form.imageUrl());
    }

    private PackageRoom findOrAddRoom(ApartmentPackage item, Integer roomId) {
        if (roomId != null) {
            return item.getRooms().stream().filter(room -> roomId.equals(room.getId())).findFirst()
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "rooms",
                            "Có phòng đã bị người khác xóa, hãy tải lại trang"));
        }
        PackageRoom room = new PackageRoom();
        room.setApartmentPackage(item);
        item.getRooms().add(room);
        return room;
    }

    private void fillRoom(PackageRoom room, RequestPackageRoom form) {
        room.setName(form.name());
        room.setLengthCm(form.lengthCm());
        room.setWidthCm(form.widthCm());
        room.setHeightCm(form.heightCm());
        room.setLayout(form.layout());
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (RoomPlacement placement : form.layout()) {
            boolean onFloor = placement.x() != null && placement.z() != null && placement.turn() != null;
            boolean onWall = placement.wall() != null && placement.along() != null && placement.y() != null;
            if (onFloor == onWall) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "rooms",
                        "Phòng " + form.name() + " có món đồ thiếu vị trí");
            }
            quantities.merge(placement.productId(), 1, Integer::sum);
        }
        // Món nào còn trong phòng thì chỉ đổi số lượng, món mới thì thêm dòng
        room.getItems().removeIf(roomItem -> !quantities.containsKey(roomItem.getProduct().getId()));
        for (RoomItem roomItem : room.getItems()) {
            roomItem.setQuantity(quantities.remove(roomItem.getProduct().getId()));
        }
        quantities.forEach((productId, quantity) -> {
            RoomItem roomItem = new RoomItem();
            roomItem.setRoom(room);
            roomItem.setProduct(productRepository.findById(productId)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "rooms",
                            "Không tìm thấy sản phẩm số " + productId)));
            roomItem.setQuantity(quantity);
            room.getItems().add(roomItem);
        });
    }

    private ApartmentPackage find(Integer id) {
        return packageRepository.findById(id).orElseThrow(this::notFound);
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy gói căn hộ");
    }

    private ResponseAdminApartmentPackage toAdmin(ApartmentPackage item) {
        return new ResponseAdminApartmentPackage(item.getId(), item.getName(), item.getSlug(),
                item.getApartmentType(), item.getAreaM2(), item.getPackagePrice(), item.getDescription(),
                item.getImageUrl(), item.isActive(), toRooms(item));
    }

    private List<ResponsePackageRoom> toRooms(ApartmentPackage item) {
        return item.getRooms().stream()
                .map(room -> new ResponsePackageRoom(room.getId(), room.getName(), room.getLengthCm(),
                        room.getWidthCm(), room.getHeightCm(), room.getItems().stream().map(this::toItem).toList(),
                        room.getLayout()))
                .toList();
    }

    private ResponseRoomItem toItem(RoomItem item) {
        Product product = item.getProduct();
        return new ResponseRoomItem(product.getId(), product.getName(), product.getSlug(),
                ProductService.firstImage(product), item.getQuantity(), product.getPrice());
    }
}
