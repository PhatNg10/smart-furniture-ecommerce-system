package com.smartfurniture.repository;

import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.SalePackage;
import com.smartfurniture.entity.SaleProduct;
import com.smartfurniture.entity.Voucher;
import com.smartfurniture.entity.VoucherPolicy;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.entity.enums.ProductType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test đợt giảm giá và voucher. */
class PromotionRepositoryTest extends RepositoryTest {

    @Autowired
    SaleProductRepository saleProductRepository;

    @Autowired
    SalePackageRepository salePackageRepository;

    @Autowired
    VoucherRepository voucherRepository;

    @Test
    @DisplayName("Tìm đợt giảm giá sản phẩm đang chạy và phát hiện trùng thời gian")
    void saleProduct() {
        Product sofa = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        SaleProduct sale = new SaleProduct();
        sale.setProduct(sofa);
        sale.setDiscountPercent(10);
        sale.setStartAt(NOW.minusDays(1));
        sale.setEndAt(NOW.plusDays(1));
        em.persist(sale);

        assertEquals(1, saleProductRepository.findRunning(List.of(sofa.getId()), NOW).size());
        assertEquals(0, saleProductRepository.findRunning(List.of(sofa.getId()), NOW.plusDays(2)).size());
        assertFalse(saleProductRepository.findOverlap(sofa.getId(), NOW, NOW.plusDays(9)).isEmpty());
        assertTrue(saleProductRepository.findOverlap(sofa.getId(), NOW.plusDays(2), NOW.plusDays(9)).isEmpty());
    }

    @Test
    @DisplayName("Tìm đợt giảm giá gói căn hộ đang chạy và phát hiện trùng thời gian")
    void salePackage() {
        Product table = product("Bàn ăn", ProductType.DINING_TABLE, 2000, 1);
        ApartmentPackage a = apartmentPackage("Gói studio", ApartmentType.STUDIO, table);
        SalePackage sale = new SalePackage();
        sale.setApartmentPackage(a);
        sale.setDiscountPercent(10);
        sale.setStartAt(NOW.minusDays(1));
        sale.setEndAt(NOW.plusDays(1));
        em.persist(sale);

        assertEquals(1, salePackageRepository.findRunning(List.of(a.getId()), NOW).size());
        assertFalse(salePackageRepository.findOverlap(a.getId(), NOW, NOW.plusDays(9)).isEmpty());
        assertTrue(salePackageRepository.findOverlap(a.getId(), NOW.plusDays(2), NOW.plusDays(9)).isEmpty());
    }

    @Test
    @DisplayName("Voucher hết lượt thì không dùng thêm được, trả lại lượt thì dùng tiếp được")
    void voucherUsage() {
        VoucherPolicy policy = new VoucherPolicy();
        policy.setName("Giảm 5%");
        policy.setMinOrderValue(money(0));
        em.persist(policy);
        Voucher voucher = new Voucher();
        voucher.setCode("TET2027");
        voucher.setPolicy(policy);
        voucher.setDiscountPercent(5);
        voucher.setStartAt(NOW);
        voucher.setEndAt(NOW.plusDays(9));
        voucher.setUsageLimit(1);
        em.persist(voucher);
        Integer id = voucher.getId();

        assertTrue(voucherRepository.existsActive("TET2027", NOW, 0));
        assertFalse(voucherRepository.existsActive("TET2027", NOW.plusDays(10), 0));
        assertFalse(voucherRepository.existsActive("TET2027", NOW, id));
        assertEquals(1, voucherRepository.useOnce(id));
        assertEquals(0, voucherRepository.useOnce(id));
        assertEquals(1, voucherRepository.giveBackOnce(id));
        assertEquals(0, voucherRepository.giveBackOnce(id));
        assertEquals(5, voucherRepository.findByCodeOrderByIdDesc("TET2027").getFirst().getDiscountPercent());
    }
}
