package com.smartfurniture.repository;

import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Campaign;
import com.smartfurniture.entity.CampaignDailyCost;
import com.smartfurniture.entity.ChatSession;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.EventLog;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.OrderItem;
import com.smartfurniture.entity.PackageRoom;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.Province;
import com.smartfurniture.entity.RoomItem;
import com.smartfurniture.entity.Staff;
import com.smartfurniture.entity.Ward;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.entity.enums.CampaignChannel;
import com.smartfurniture.entity.enums.ChatSessionStatus;
import com.smartfurniture.entity.enums.DeviceType;
import com.smartfurniture.entity.enums.EventName;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.ProductType;
import com.smartfurniture.entity.enums.StaffType;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Phần dùng chung của các test repository: kết nối database test và các hàm tạo dữ liệu mẫu. */
@SpringBootTest
@ActiveProfiles("test")
// Mỗi test chạy xong thì dữ liệu được hoàn lại như cũ
@Transactional
abstract class RepositoryTest {

    static final LocalDateTime NOW = LocalDateTime.now();
    static final LocalDateTime FROM = NOW.minusDays(30);
    static final LocalDateTime TO = NOW.plusDays(1);
    static final Pageable FIRST_PAGE = PageRequest.of(0, 10);

    @Autowired
    EntityManager em;

    private int counter;

    /** Ghi dữ liệu xuống MySQL rồi xóa bộ nhớ tạm, để lần đọc sau lấy đúng từ database. */
    void saveAndClear() {
        em.flush();
        em.clear();
    }

    static BigDecimal money(long amount) {
        return BigDecimal.valueOf(amount);
    }

    /** So sánh số tiền, bỏ qua khác biệt phần thập phân như 5000 và 5000.00. */
    static void assertMoney(long expected, BigDecimal actual) {
        assertEquals(0, money(expected).compareTo(actual), "Mong đợi " + expected + ", nhận được " + actual);
    }

    Customer customer(String username) {
        Customer c = new Customer();
        c.setEmail(username + "@gmail.com");
        c.setUsername(username);
        c.setPasswordHash("hash");
        c.setFullName("Khách " + username);
        c.setPhone("0901234567");
        em.persist(c);
        return c;
    }

    Staff staff(String username, StaffType type, LocalDateTime chatQueueAt) {
        Staff s = new Staff();
        s.setEmail(username + "@shop.vn");
        s.setUsername(username);
        s.setPasswordHash("hash");
        s.setFullName("Nhân viên " + username);
        s.setPhone("0901234567");
        s.setAddress("1 Lê Lợi");
        s.setType(type);
        s.setChatQueueAt(chatQueueAt);
        em.persist(s);
        return s;
    }

    Product product(String name, ProductType type, long price, int stockQty) {
        Product p = new Product();
        p.setName(name);
        p.setSlug("san-pham-" + ++counter);
        p.setType(type);
        p.setPrice(money(price));
        p.setLengthCm(money(100));
        p.setWidthCm(money(50));
        p.setHeightCm(money(80));
        p.setMaterial("Gỗ sồi");
        p.setColor("Nâu");
        p.setDescription("Mô tả");
        p.setStockQty(stockQty);
        em.persist(p);
        return p;
    }

    /** Gói căn hộ có một phòng, trong phòng có một sản phẩm. */
    ApartmentPackage apartmentPackage(String name, ApartmentType type, Product productInRoom) {
        ApartmentPackage a = new ApartmentPackage();
        a.setName(name);
        a.setSlug("goi-" + ++counter);
        a.setApartmentType(type);
        a.setAreaM2(money(50));
        a.setPackagePrice(money(1000));
        a.setDescription("Mô tả");
        a.setImageUrl("/goi.jpg");

        PackageRoom room = new PackageRoom();
        room.setApartmentPackage(a);
        room.setName("Phòng khách");
        room.setLengthCm(400);
        room.setWidthCm(300);
        room.setHeightCm(280);
        a.getRooms().add(room);
        em.persist(a);

        RoomItem item = new RoomItem();
        item.setRoom(room);
        item.setProduct(productInRoom);
        item.setQuantity(1);
        room.getItems().add(item);
        em.persist(item);
        return a;
    }

    Ward ward() {
        Ward existing = em.find(Ward.class, "T1");
        if (existing != null) {
            return existing;
        }
        Province province = new Province();
        province.setCode("T");
        province.setName("TP. Hồ Chí Minh");
        em.persist(province);
        Ward ward = new Ward();
        ward.setCode("T1");
        ward.setProvince(province);
        ward.setName("Phường Bến Thành");
        em.persist(ward);
        return ward;
    }

    Order order(Customer customer, OrderStatus status) {
        Order o = new Order();
        o.setOrderCode("DH" + ++counter);
        o.setCustomer(customer);
        o.setStatus(status);
        o.setVerifyCode(String.format("%064d", counter));
        o.setAddressText("1 Lê Lợi");
        o.setWard(ward());
        o.setLat(new BigDecimal("10.776"));
        o.setLng(new BigDecimal("106.700"));
        o.setShippingFee(money(180000));
        o.setEstimatedArrivalAt(NOW.plusDays(3));
        if (status == OrderStatus.COMPLETED) {
            o.setCompletedAt(NOW);
        }
        em.persist(o);
        return o;
    }

    /** Thêm một món vào đơn. Truyền product hoặc apartmentPackage, cái còn lại để null. */
    void addItem(Order order, Product product, ApartmentPackage apartmentPackage, long lineTotal) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setApartmentPackage(apartmentPackage);
        item.setQuantity(1);
        item.setUnitPrice(money(lineTotal));
        item.setDiscountPercent(0);
        item.setLineTotal(money(lineTotal));
        order.getItems().add(item);
        em.persist(item);
        if (apartmentPackage != null) {
            for (PackageRoom room : apartmentPackage.getRooms()) {
                room.getItems().forEach(roomItem -> addPackageProduct(order, apartmentPackage, roomItem));
            }
        }
    }

    private void addPackageProduct(Order order, ApartmentPackage apartmentPackage, RoomItem roomItem) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(roomItem.getProduct());
        item.setApartmentPackage(apartmentPackage);
        item.setQuantity(roomItem.getQuantity());
        item.setVoucherDiscount(null);
        order.getItems().add(item);
        em.persist(item);
    }

    ChatSession chat(Customer customer, Staff staff, Product product, ChatSessionStatus status) {
        ChatSession s = new ChatSession();
        s.setCustomer(customer);
        s.setStaff(staff);
        s.setProduct(product);
        s.setStatus(status);
        if (staff != null) {
            s.setAcceptedAt(NOW);
        }
        em.persist(s);
        return s;
    }

    /** Chiến dịch có chi phí 500 đồng, 100 lượt hiển thị và dẫn đến một đơn hàng. */
    Campaign campaignWithPurchase(CampaignChannel channel, Order order) {
        Campaign c = new Campaign();
        c.setName("Chiến dịch Tết");
        c.setChannel(channel);
        c.setUtmCampaign("test-tet");
        c.setStartDate(LocalDate.now());
        c.setEndDate(LocalDate.now());
        c.setBudget(money(1000));
        em.persist(c);

        CampaignDailyCost cost = new CampaignDailyCost();
        cost.setCampaign(c);
        cost.setStatDate(LocalDate.now());
        cost.setImpressions(100);
        cost.setCost(money(500));
        em.persist(cost);

        EventLog event = new EventLog();
        event.setSessionId("phien-1");
        event.setEventName(EventName.PURCHASE);
        event.setPageUrl("/thanh-toan");
        event.setOrder(order);
        event.setUtmCampaign("test-tet");
        event.setDeviceType(DeviceType.MOBILE);
        event.setIpAddress("127.0.0.1");
        em.persist(event);
        return c;
    }
}
