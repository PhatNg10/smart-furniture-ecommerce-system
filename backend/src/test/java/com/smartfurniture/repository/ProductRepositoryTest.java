package com.smartfurniture.repository;

import com.smartfurniture.dto.product.RequestSearchProduct;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.Review;
import com.smartfurniture.entity.Wishlist;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.entity.enums.ProductType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test sản phẩm, gói căn hộ, danh sách yêu thích và đánh giá. */
class ProductRepositoryTest extends RepositoryTest {

    @Autowired
    ProductRepository productRepository;

    @Autowired
    ApartmentPackageRepository apartmentPackageRepository;

    @Autowired
    WishlistRepository wishlistRepository;

    @Autowired
    ReviewRepository reviewRepository;

    @Test
    @DisplayName("Tìm và lọc sản phẩm theo nhiều điều kiện")
    void searchProduct() {
        product("Ghế sofa", ProductType.SOFA, 5000, 3);
        product("Bàn ăn", ProductType.DINING_TABLE, 2000, 1);

        var noFilter = new RequestSearchProduct(null, null, null, null, null, null, null, null, null);
        var allFilters = new RequestSearchProduct("sofa", ProductType.SOFA, money(1000), money(9000),
                money(100), money(60), money(90), "sồi", "nâu");
        var tooSmall = new RequestSearchProduct(null, null, null, null, money(99), null, null, null, null);

        assertEquals(2, productRepository.search(noFilter, FIRST_PAGE).getTotalElements());
        assertEquals("Ghế sofa", productRepository.search(allFilters, FIRST_PAGE).getContent().getFirst().getName());
        assertEquals(0, productRepository.search(tooSmall, FIRST_PAGE).getTotalElements());
    }

    @Test
    @DisplayName("Sản phẩm ngừng bán không hiện ra cho khách")
    void hideInactiveProduct() {
        Product product = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        assertTrue(productRepository.findBySlugAndActiveTrue(product.getSlug()).isPresent());

        product.setActive(false);
        assertTrue(productRepository.findBySlugAndActiveTrue(product.getSlug()).isEmpty());
        assertTrue(productRepository.existsBySlug(product.getSlug()));
    }

    @Test
    @DisplayName("Trừ kho không bao giờ xuống dưới 0")
    void changeStock() {
        Long id = product("Ghế sofa", ProductType.SOFA, 5000, 3).getId();

        assertEquals(1, productRepository.changeStock(id, -3));
        assertEquals(0, productRepository.changeStock(id, -1));
        assertEquals(1, productRepository.changeStock(id, 5));
        assertEquals(5, productRepository.findById(id).orElseThrow().getStockQty());
    }

    @Test
    @DisplayName("Lọc gói căn hộ theo loại, đọc được phòng và sản phẩm trong gói")
    void findPackage() {
        Product table = product("Bàn ăn", ProductType.DINING_TABLE, 2000, 1);
        ApartmentPackage saved = apartmentPackage("Gói 2 phòng ngủ", ApartmentType.TWO_BEDROOM, table);
        saveAndClear();

        assertEquals(1, apartmentPackageRepository.findByActiveTrue(FIRST_PAGE).getTotalElements());
        assertEquals(0, apartmentPackageRepository
                .findByActiveTrueAndApartmentType(ApartmentType.STUDIO, FIRST_PAGE).getTotalElements());
        assertTrue(apartmentPackageRepository.existsBySlug(saved.getSlug()));
        ApartmentPackage found = apartmentPackageRepository.findBySlugAndActiveTrue(saved.getSlug()).orElseThrow();
        assertEquals("Bàn ăn", found.getRooms().getFirst().getItems().getFirst().getProduct().getName());
    }

    @Test
    @DisplayName("Chỉ báo giảm giá cho khách đồng ý nhận email và chưa được báo")
    void wishlistNotify() {
        Product sofa = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        Customer agreed = customer("an");
        agreed.setEmailOptIn(true);
        for (Customer c : List.of(agreed, customer("binh"))) {
            Wishlist w = new Wishlist();
            w.setCustomer(c);
            w.setProduct(sofa);
            em.persist(w);
        }

        List<Wishlist> toNotify = wishlistRepository.findToNotify(sofa.getId(), NOW);
        assertEquals(1, toNotify.size());
        assertEquals("an", toNotify.getFirst().getCustomer().getUsername());

        toNotify.getFirst().setNotifiedAt(NOW.plusMinutes(5));
        assertEquals(0, wishlistRepository.findToNotify(sofa.getId(), NOW).size());
        assertEquals(1, wishlistRepository.findByCustomerIdOrderByAddedAtDesc(agreed.getId()).size());
    }

    @Test
    @DisplayName("Đếm đánh giá tốt, không tốt và tìm lại đánh giá cũ của khách")
    void review() {
        Product sofa = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        Customer an = customer("an");
        Review review = new Review();
        review.setCustomer(an);
        review.setProduct(sofa);
        review.setPositive(true);
        em.persist(review);

        assertEquals(1, reviewRepository.countByProductIdAndPositive(sofa.getId(), true));
        assertEquals(0, reviewRepository.countByProductIdAndPositive(sofa.getId(), false));
        assertTrue(reviewRepository.findByCustomerIdAndProductId(an.getId(), sofa.getId()).isPresent());
        assertEquals(1, reviewRepository.findByProductIdOrderByCreatedAtDesc(sofa.getId(), FIRST_PAGE).getTotalElements());
    }
}
