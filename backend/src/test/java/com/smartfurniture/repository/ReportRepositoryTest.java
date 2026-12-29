package com.smartfurniture.repository;

import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.AuditLog;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.OrderCancellation;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.entity.enums.CampaignChannel;
import com.smartfurniture.entity.enums.CancelledBy;
import com.smartfurniture.entity.enums.ChatSessionStatus;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.ProductType;
import com.smartfurniture.entity.enums.StaffType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test số liệu báo cáo, kết quả chiến dịch và cảnh báo an toàn. */
class ReportRepositoryTest extends RepositoryTest {

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    CampaignRepository campaignRepository;

    @Autowired
    ChatSessionRepository chatSessionRepository;

    @Autowired
    OrderCancellationRepository orderCancellationRepository;

    @Autowired
    AuditLogRepository auditLogRepository;

    @Test
    @DisplayName("Doanh thu chỉ tính đơn hoàn tất, lọc được theo loại sản phẩm và kênh")
    void revenue() {
        Product sofa = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        Product table = product("Bàn ăn", ProductType.DINING_TABLE, 2000, 1);
        Order done = order(customer("an"), OrderStatus.COMPLETED);
        addItem(done, sofa, null, 5000);
        addItem(done, table, null, 2000);
        addItem(order(customer("binh"), OrderStatus.CANCELLED), sofa, null, 5000);
        campaignWithPurchase(CampaignChannel.PINTEREST, done);

        var all = orderRepository.findRevenueByDate(FROM, TO, null, null);
        assertEquals(1, all.size());
        assertEquals(1, all.getFirst().orderCount());
        assertMoney(7000, all.getFirst().revenue());
        assertMoney(5000, orderRepository
                .findRevenueByDate(FROM, TO, ProductType.SOFA, CampaignChannel.PINTEREST).getFirst().revenue());
        assertTrue(orderRepository.findRevenueByDate(FROM, TO, null, CampaignChannel.EMAIL).isEmpty());
    }

    @Test
    @DisplayName("Giá trị đơn trung bình chỉ tính đơn có mua gói")
    void averageOrderValue() {
        Product sofa = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        ApartmentPackage a = apartmentPackage("Gói 2 phòng ngủ", ApartmentType.TWO_BEDROOM, sofa);
        Customer an = customer("an");
        Order packageAndSofa = order(an, OrderStatus.COMPLETED);
        addItem(packageAndSofa, null, a, 1000);
        addItem(packageAndSofa, sofa, null, 5000);
        addItem(order(an, OrderStatus.COMPLETED), null, a, 2000);
        addItem(order(an, OrderStatus.COMPLETED), sofa, null, 9000);

        var result = orderRepository.findAverageValueByApartmentType(FROM, TO, null);
        assertEquals(1, result.size());
        assertEquals(2, result.getFirst().orderCount());
        assertMoney(4000, result.getFirst().averageValue());
        assertTrue(orderRepository.findAverageValueByApartmentType(FROM, TO, CampaignChannel.EMAIL).isEmpty());
    }

    @Test
    @DisplayName("Lấy vị trí giao của đơn hoàn tất")
    void customerLocation() {
        Order done = order(customer("an"), OrderStatus.COMPLETED);
        addItem(done, product("Ghế sofa", ProductType.SOFA, 5000, 3), null, 5000);
        campaignWithPurchase(CampaignChannel.PINTEREST, done);

        assertEquals("TP. Hồ Chí Minh",
                orderRepository.findCustomerLocations(FROM, TO, null, null).getFirst().provinceName());
        assertEquals(1, orderRepository
                .findCustomerLocations(FROM, TO, ProductType.SOFA, CampaignChannel.PINTEREST).size());
        assertTrue(orderRepository.findCustomerLocations(FROM, TO, ProductType.BED, null).isEmpty());
        assertTrue(orderRepository.findCustomerLocations(FROM, TO, null, CampaignChannel.EMAIL).isEmpty());
    }

    @Test
    @DisplayName("Tính chi phí, lượt truy cập, số đơn và doanh thu của chiến dịch")
    void campaignResult() {
        Order done = order(customer("an"), OrderStatus.COMPLETED);
        addItem(done, product("Ghế sofa", ProductType.SOFA, 5000, 3), null, 5000);
        campaignWithPurchase(CampaignChannel.PINTEREST, done);
        LocalDate today = LocalDate.now();

        var result = campaignRepository.findResults(today, today.plusDays(1), FROM, TO, null, null).getFirst();
        assertEquals(100, result.impressions());
        assertMoney(500, result.cost());
        assertEquals(1, result.visitCount());
        assertEquals(1, result.orderCount());
        assertMoney(5000, result.revenue());
        assertTrue(campaignRepository.existsByUtmCampaign("test-tet"));

        var bed = campaignRepository
                .findResults(today, today.plusDays(1), FROM, TO, ProductType.BED, null).getFirst();
        assertEquals(1, bed.visitCount());
        assertEquals(0, bed.orderCount());
        assertMoney(0, bed.revenue());
    }

    @Test
    @DisplayName("Đếm khách mở chat, được tư vấn và mua hàng sau khi chat")
    void conversionFunnel() {
        Customer an = customer("an");
        Product sofa = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        chat(an, staff("nv1", StaffType.STAFF, null), sofa, ChatSessionStatus.CLOSED);
        chat(customer("binh"), null, null, ChatSessionStatus.MISSED);
        order(an, OrderStatus.COMPLETED);

        assertEquals(2, chatSessionRepository.countCustomersOpenedChat(FROM, TO, null, null));
        assertEquals(1, chatSessionRepository.countCustomersOpenedChat(FROM, TO, ProductType.SOFA, null));
        assertEquals(0, chatSessionRepository.countCustomersOpenedChat(FROM, TO, null, CampaignChannel.EMAIL));
        assertEquals(1, chatSessionRepository.countCustomersConsulted(FROM, TO, null, null));
        assertEquals(1, chatSessionRepository.countCustomersOrderedAfterChat(FROM, TO, List.of(OrderStatus.COMPLETED),
                null, null));
        assertEquals(0, chatSessionRepository.countCustomersOrderedAfterChat(FROM, TO, List.of(OrderStatus.DEPOSITED),
                null, null));

        var consulted = chatSessionRepository.findMostConsulted(FROM, TO, null, null, Limit.of(5));
        assertEquals(1, consulted.size());
        assertEquals("Ghế sofa", consulted.getFirst().name());
    }

    @Test
    @DisplayName("Cảnh báo khách hủy nhiều đơn và địa chỉ IP đăng nhập sai nhiều lần")
    void safetyAlert() {
        Customer an = customer("an");
        for (int i = 0; i < 3; i++) {
            OrderCancellation cancellation = new OrderCancellation();
            cancellation.setOrder(order(an, OrderStatus.CANCELLED));
            cancellation.setCancelledBy(CancelledBy.CUSTOMER);
            em.persist(cancellation);
            AuditLog log = new AuditLog();
            log.setAction("LOGIN_FAILED");
            log.setIpAddress("203.0.113.5");
            em.persist(log);
        }

        assertEquals("an@gmail.com", orderCancellationRepository.findAbnormalCancels(FROM, 3).getFirst().subject());
        assertTrue(orderCancellationRepository.findAbnormalCancels(FROM, 4).isEmpty());
        assertEquals(3, auditLogRepository.findAbnormalLogins("LOGIN_FAILED", FROM, 3).getFirst().count());
        assertEquals(3, auditLogRepository.search(null, FROM, TO, FIRST_PAGE).getTotalElements());
        assertEquals(0, auditLogRepository.search("LOGOUT", FROM, TO, FIRST_PAGE).getTotalElements());
    }
}
