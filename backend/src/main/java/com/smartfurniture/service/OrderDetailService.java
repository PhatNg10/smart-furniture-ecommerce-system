package com.smartfurniture.service;

import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.customer.ResponseCustomer;
import com.smartfurniture.dto.order.CheckoutMethod;
import com.smartfurniture.dto.order.RequestSearchOrder;
import com.smartfurniture.dto.order.ResponseInvoiceCheck;
import com.smartfurniture.dto.order.ResponseOrderCancellation;
import com.smartfurniture.dto.order.ResponseOrderDetail;
import com.smartfurniture.dto.order.ResponseOrderItem;
import com.smartfurniture.dto.order.ResponseOrderSummary;
import com.smartfurniture.dto.order.ResponsePackageItem;
import com.smartfurniture.dto.order.ResponseStaffOrderDetail;
import com.smartfurniture.dto.payment.ResponsePayment;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.OrderItem;
import com.smartfurniture.entity.Payment;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.enums.PaymentMethod;
import com.smartfurniture.entity.enums.PaymentType;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.InstallSlotRepository;
import com.smartfurniture.repository.OrderCancellationRepository;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Xem danh sách và chi tiết đơn hàng. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderDetailService {

    private static final int PAGE_SIZE = 20;

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final InstallSlotRepository installSlotRepository;
    private final OrderCancellationRepository orderCancellationRepository;
    private final ReturnService returnService;
    private final CustomerService customerService;
    private final OrderMoneyService orderMoneyService;

    public ResponsePage<ResponseOrderSummary> getMine(Long customerId, int page) {
        return toPage(orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId, PageRequest.of(page, PAGE_SIZE)));
    }

    public ResponsePage<ResponseOrderSummary> search(RequestSearchOrder filter, int page) {
        return toPage(orderRepository.search(ProductService.blankToNull(filter.keyword()), filter.status(),
                filter.fromDate() == null ? null : filter.fromDate().atStartOfDay(),
                filter.toDate() == null ? null : filter.toDate().plusDays(1).atStartOfDay(),
                Boolean.TRUE.equals(filter.needsRefund()),
                PageRequest.of(page, PAGE_SIZE, Sort.by("id").descending())));
    }

    public ResponseOrderDetail getForCustomer(Long orderId, Long customerId) {
        return toDetail(orderRepository.findByIdAndCustomerId(orderId, customerId).orElseThrow(OrderDetailService::notFound));
    }

    public ResponseStaffOrderDetail getForStaff(Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(OrderDetailService::notFound);
        List<Payment> payments = paymentRepository.findByOrderIdOrderById(orderId);
        ResponseCustomer customer = customerService.toResponse(order.getCustomer());
        return new ResponseStaffOrderDetail(toDetail(order), customer,
                order.getStaff() == null ? null : order.getStaff().getFullName(), order.getLat(), order.getLng(),
                installSlotRepository.findByOrderId(orderId).map(slot -> slot.getTeam().getName()).orElse(null),
                payments.stream().map(payment -> new ResponsePayment(payment.getId(), payment.getType(),
                        payment.getMethod(), payment.getAmount(), payment.getStatus(), payment.getPaidAt(),
                        payment.getCreatedAt())).toList(),
                orderMoneyService.refundDue(order, payments));
    }

    /** Thông tin gốc của hóa đơn, để so với tờ hóa đơn đang cầm khi quét mã QR. */
    public ResponseInvoiceCheck checkInvoice(String verifyCode) {
        Order order = orderRepository.findByVerifyCode(verifyCode)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Hóa đơn không có trong hệ thống"));
        return new ResponseInvoiceCheck(order.getOrderCode(), order.getCreatedAt(), order.getStatus(),
                toItems(order), orderMoneyService.itemsTotal(order), orderMoneyService.voucherDiscount(order),
                order.getShippingFee(), orderMoneyService.total(order));
    }

    static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
    }

    // Không nhập người nhận thì chính khách đặt là người nhận
    static String receiverName(Order order) {
        return order.getReceiverName() == null ? order.getCustomer().getFullName() : order.getReceiverName();
    }

    static String receiverPhone(Order order) {
        return order.getReceiverPhone() == null ? order.getCustomer().getPhone() : order.getReceiverPhone();
    }

    static String fullAddress(Order order) {
        return order.getAddressText() + ", " + order.getWard().getName() + ", "
                + order.getWard().getProvince().getName();
    }

    static String displayName(Customer customer) {
        return customer.getFullName() == null ? customer.getUsername() : customer.getFullName();
    }

    private ResponseOrderDetail toDetail(Order order) {
        List<Payment> payments = paymentRepository.findByOrderIdOrderById(order.getId());
        BigDecimal total = orderMoneyService.total(order);
        BigDecimal paid = orderMoneyService.paid(payments);
        BigDecimal remaining = switch (order.getStatus()) {
            case CANCELLED, EXPIRED, RETURNED -> BigDecimal.ZERO;
            default -> total.subtract(paid).max(BigDecimal.ZERO);
        };
        boolean invoiceAvailable = orderMoneyService.isInvoiceAvailable(order, payments);
        boolean paidByQr = payments.stream().anyMatch(payment ->
                payment.getType() == PaymentType.FINAL && payment.getMethod() == PaymentMethod.VIETQR);
        return new ResponseOrderDetail(order.getId(), order.getOrderCode(), order.getStatus(), toItems(order),
                receiverName(order), receiverPhone(order), fullAddress(order), order.getNote(),
                order.getVoucher() == null ? null : order.getVoucher().getCode(),
                orderMoneyService.itemsTotal(order), orderMoneyService.voucherDiscount(order),
                order.getShippingFee(), total,
                paidByQr ? CheckoutMethod.QR : CheckoutMethod.COD, paid, remaining,
                order.getEstimatedArrivalAt().toLocalDate(), order.getEstimatedArrivalAt(), order.getCreatedAt(),
                order.getCompletedAt(), invoiceAvailable, invoiceAvailable ? order.getVerifyCode() : null,
                orderCancellationRepository.findById(order.getId())
                        .map(cancellation -> new ResponseOrderCancellation(cancellation.getReason(),
                                cancellation.getReason() == null ? null : cancellation.getReason().getLabel(),
                                cancellation.getNote(), cancellation.getCancelledBy(), cancellation.getCreatedAt()))
                        .orElse(null),
                returnService.getByOrder(order), orderMoneyService.refundDue(order, payments));
    }

    /** Các món khách mua. Món trong gói không đứng riêng mà nằm trong gói của nó. */
    static List<ResponseOrderItem> toItems(Order order) {
        return order.getItems().stream().filter(item -> !item.isInPackage())
                .map(item -> toItem(item, packageItems(order, item))).toList();
    }

    private static ResponseOrderItem toItem(OrderItem item, List<ResponsePackageItem> packageItems) {
        Product product = item.getProduct();
        ApartmentPackage apartmentPackage = item.getApartmentPackage();
        BigDecimal lineTotal = item.getLineTotal().add(item.getVoucherDiscount());
        return product != null
                ? new ResponseOrderItem(product.getId(), null, product.getName(), product.getSlug(),
                ProductService.firstImage(product), item.getQuantity(), item.getUnitPrice(),
                item.getDiscountPercent(), lineTotal, packageItems)
                : new ResponseOrderItem(null, apartmentPackage.getId(), apartmentPackage.getName(),
                apartmentPackage.getSlug(), apartmentPackage.getImageUrl(), item.getQuantity(), item.getUnitPrice(),
                item.getDiscountPercent(), lineTotal, packageItems);
    }

    private static List<ResponsePackageItem> packageItems(Order order, OrderItem packageLine) {
        if (packageLine.getApartmentPackage() == null) {
            return List.of();
        }
        return order.getItems().stream()
                .filter(item -> item.isInPackage()
                        && item.getApartmentPackage().getId().equals(packageLine.getApartmentPackage().getId()))
                .map(item -> new ResponsePackageItem(item.getProduct().getName(), item.getProduct().getSlug(),
                        item.getQuantity() / packageLine.getQuantity()))
                .toList();
    }

    /** Đổi các đơn sang dạng dùng cho trang danh sách. */
    // Ngày lắp cũng là ngày dự kiến giao, nên đơn đã trả lại chỗ lắp vẫn biết được ngày đã chọn
    ResponsePage<ResponseOrderSummary> toPage(Page<Order> orders) {
        Map<Long, List<Payment>> payments = paymentRepository
                .findByOrderIdInOrderById(orders.map(Order::getId).getContent()).stream()
                .collect(Collectors.groupingBy(payment -> payment.getOrder().getId()));
        return ResponsePage.from(orders.map(order -> new ResponseOrderSummary(order.getId(), order.getOrderCode(),
                displayName(order.getCustomer()), order.getStatus(), toItems(order), orderMoneyService.total(order),
                orderMoneyService.refundDue(order, payments.getOrDefault(order.getId(), List.of())),
                order.getEstimatedArrivalAt().toLocalDate(), order.getCreatedAt(), order.getCompletedAt())));
    }
}
