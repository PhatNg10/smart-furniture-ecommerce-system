package com.smartfurniture.repository;

import com.smartfurniture.entity.Cart;
import com.smartfurniture.entity.CartItem;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.InstallSlot;
import com.smartfurniture.entity.InstallTeam;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.Payment;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.ReturnRequest;
import com.smartfurniture.entity.Voucher;
import com.smartfurniture.entity.VoucherPolicy;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.PaymentMethod;
import com.smartfurniture.entity.enums.PaymentStatus;
import com.smartfurniture.entity.enums.PaymentType;
import com.smartfurniture.entity.enums.ProductType;
import com.smartfurniture.entity.enums.ReturnReason;
import com.smartfurniture.entity.enums.ReturnStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test giỏ hàng, đơn hàng, thanh toán, hoàn trả, lịch lắp và địa chỉ. */
class OrderRepositoryTest extends RepositoryTest {

    @Autowired
    CartRepository cartRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    PaymentRepository paymentRepository;

    @Autowired
    ReturnRequestRepository returnRequestRepository;

    @Autowired
    InstallTeamRepository installTeamRepository;

    @Autowired
    InstallSlotRepository installSlotRepository;

    @Autowired
    ProvinceRepository provinceRepository;

    @Autowired
    WardRepository wardRepository;

    @Test
    @DisplayName("Đọc giỏ hàng kèm các món trong giỏ")
    void cart() {
        Customer an = customer("an");
        Cart cart = new Cart();
        cart.setCustomer(an);
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setProduct(product("Ghế sofa", ProductType.SOFA, 5000, 3));
        item.setQuantity(2);
        cart.getItems().add(item);
        em.persist(cart);
        saveAndClear();

        Cart found = cartRepository.findByCustomerId(an.getId()).orElseThrow();
        assertEquals("Ghế sofa", found.getItems().getFirst().getProduct().getName());
    }

    @Test
    @DisplayName("Khách chỉ xem được đơn của mình")
    void customerSeesOwnOrder() {
        Customer an = customer("an");
        Customer binh = customer("binh");
        Order order = order(an, OrderStatus.PENDING_PAYMENT);

        assertTrue(orderRepository.findByIdAndCustomerId(order.getId(), an.getId()).isPresent());
        assertTrue(orderRepository.findByIdAndCustomerId(order.getId(), binh.getId()).isEmpty());
        assertEquals(1, orderRepository.findByCustomerIdOrderByCreatedAtDesc(an.getId(), FIRST_PAGE).getTotalElements());
    }

    @Test
    @DisplayName("Tìm đơn theo mã đơn, mã trên hóa đơn và khóa đơn để sửa")
    void findOrder() {
        Order order = order(customer("an"), OrderStatus.DEPOSITED);

        assertTrue(orderRepository.existsByOrderCode(order.getOrderCode()));
        assertTrue(orderRepository.findByVerifyCode(order.getVerifyCode()).isPresent());
        assertTrue(orderRepository.findByIdForUpdate(order.getId()).isPresent());
    }

    @Test
    @DisplayName("Nhân viên lọc đơn theo từ khóa, trạng thái và thời gian")
    void searchOrder() {
        Order done = order(customer("an"), OrderStatus.COMPLETED);
        order(customer("binh"), OrderStatus.PENDING_PAYMENT);

        assertEquals(2, orderRepository.search(null, null, null, null, false, FIRST_PAGE).getTotalElements());
        assertEquals(1, orderRepository.search("Khách binh", null, null, null, false, FIRST_PAGE).getTotalElements());
        assertEquals(List.of(done),
                orderRepository.search(null, OrderStatus.COMPLETED, FROM, TO, false, FIRST_PAGE).getContent());
    }

    @Test
    @DisplayName("Tìm đơn quá hạn thanh toán")
    void expiredOrder() {
        order(customer("an"), OrderStatus.PENDING_PAYMENT);

        assertEquals(1, orderRepository.findIdsByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT, TO).size());
        assertEquals(0, orderRepository.findIdsByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT, FROM).size());
    }

    @Test
    @DisplayName("Mỗi khách dùng một voucher một lần, đơn hết hạn thì được dùng lại")
    void voucherOncePerCustomer() {
        VoucherPolicy policy = new VoucherPolicy();
        policy.setName("Giảm 5%");
        policy.setDiscountPercent(5);
        policy.setMinOrderValue(money(0));
        em.persist(policy);
        Voucher voucher = new Voucher();
        voucher.setCode("TET2027");
        voucher.setPolicy(policy);
        voucher.setStartAt(NOW);
        voucher.setEndAt(TO);
        voucher.setUsageLimit(9);
        em.persist(voucher);
        Customer an = customer("an");
        Order order = order(an, OrderStatus.PENDING_PAYMENT);
        order.setVoucher(voucher);

        assertTrue(orderRepository.hasUsedVoucher(an.getId(), voucher.getId()));
        order.setStatus(OrderStatus.EXPIRED);
        assertFalse(orderRepository.hasUsedVoucher(an.getId(), voucher.getId()));
    }

    @Test
    @DisplayName("Đã mua lẻ hoặc mua trong gói đều tính là đã mua sản phẩm")
    void hasPurchased() {
        Product sofa = product("Ghế sofa", ProductType.SOFA, 5000, 3);
        Product table = product("Bàn ăn", ProductType.DINING_TABLE, 2000, 1);
        Customer an = customer("an");
        Customer binh = customer("binh");
        addItem(order(an, OrderStatus.COMPLETED), sofa, null, 5000);
        addItem(order(binh, OrderStatus.COMPLETED), null, apartmentPackage("Gói studio", ApartmentType.STUDIO, table), 1000);

        assertTrue(orderRepository.hasPurchased(an.getId(), sofa.getId()));
        assertTrue(orderRepository.hasPurchased(binh.getId(), table.getId()));
        assertFalse(orderRepository.hasPurchased(binh.getId(), sofa.getId()));
    }

    @Test
    @DisplayName("Tìm khoản tiền theo nội dung chuyển khoản và nhận ra giao dịch đã ghi")
    void payment() {
        Order order = order(customer("an"), OrderStatus.DEPOSITED);
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setType(PaymentType.FINAL);
        payment.setMethod(PaymentMethod.VIETQR);
        payment.setAmount(money(5000));
        payment.setTransferContent("CK001");
        payment.setBankTxnId("92704");
        payment.setStatus(PaymentStatus.PAID);
        em.persist(payment);

        assertTrue(paymentRepository.findByTransferContent("CK001").isPresent());
        assertTrue(paymentRepository.existsByBankTxnId("92704"));
        assertFalse(paymentRepository.existsByBankTxnId("1"));
        assertEquals(1, paymentRepository.findByOrderIdOrderById(order.getId()).size());
    }

    @Test
    @DisplayName("Nhận ra đơn đang có yêu cầu hoàn trả chờ duyệt")
    void returnRequest() {
        Order order = order(customer("an"), OrderStatus.COMPLETED);
        ReturnRequest request = new ReturnRequest();
        request.setOrder(order);
        request.setStatus(ReturnStatus.PENDING);
        request.setReason(ReturnReason.DAMAGED);
        em.persist(request);

        assertTrue(returnRequestRepository.existsByOrderIdAndStatus(order.getId(), ReturnStatus.PENDING));
        assertFalse(returnRequestRepository.existsByOrderIdAndStatus(order.getId(), ReturnStatus.APPROVED));
        assertEquals(1, returnRequestRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).size());
        assertEquals(1, returnRequestRepository.findByStatusOrderByCreatedAt(ReturnStatus.PENDING, FIRST_PAGE).getTotalElements());
    }

    @Test
    @DisplayName("Chỉ tính và chỉ giữ đội còn trống trong ngày")
    void installSlot() {
        LocalDate day = LocalDate.now().plusDays(1);
        Order order = order(customer("an"), OrderStatus.DEPOSITED);
        for (int teamId = 101; teamId <= 102; teamId++) {
            InstallTeam team = new InstallTeam();
            team.setId(teamId);
            team.setName("Đội " + teamId);
            team.setPhone("0901234567");
            em.persist(team);
            InstallSlot slot = new InstallSlot();
            slot.setWorkDate(day);
            slot.setTeam(team);
            slot.setOrder(teamId == 101 ? order : null);
            em.persist(slot);
        }

        assertTrue(installTeamRepository.findByActiveTrueOrderById().stream().anyMatch(team -> team.getId() == 101));
        assertEquals(1, installSlotRepository.findAvailableDates(day, day).getFirst().freeTeams());
        InstallSlot free = installSlotRepository
                .findFirstByWorkDateAndOrderIsNullAndTeamActiveTrueOrderByTeamId(day).orElseThrow();
        assertEquals(102, free.getTeam().getId());
        assertEquals(101, installSlotRepository.findByOrderId(order.getId()).orElseThrow().getTeam().getId());
        assertEquals(2, installSlotRepository.findByWorkDateBetweenOrderByWorkDateAscTeamIdAsc(day, day).size());
        assertTrue(installSlotRepository.existsByWorkDateAndTeamId(day, 101));
    }

    @Test
    @DisplayName("Lấy danh mục tỉnh và phường của tỉnh")
    void address() {
        ward();

        assertTrue(provinceRepository.findAllByOrderByName().stream().anyMatch(province -> province.getCode().equals("T")));
        assertEquals("Phường Bến Thành", wardRepository.findByProvinceCodeOrderByName("T").getFirst().getName());
    }
}
