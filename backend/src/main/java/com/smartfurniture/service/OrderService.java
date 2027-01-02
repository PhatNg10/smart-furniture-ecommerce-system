package com.smartfurniture.service;

import com.smartfurniture.client.OpenRouteServiceClient;
import com.smartfurniture.client.Route;
import com.smartfurniture.dto.order.CheckoutMethod;
import com.smartfurniture.dto.order.RequestCreateOrder;
import com.smartfurniture.dto.order.RequestCreateStoreOrder;
import com.smartfurniture.dto.order.RequestPreviewOrder;
import com.smartfurniture.dto.order.RequestPreviewStoreOrder;
import com.smartfurniture.dto.order.ResponseOrderItem;
import com.smartfurniture.dto.order.ResponseOrderPreview;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.Customer;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.OrderItem;
import com.smartfurniture.entity.Payment;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.Ward;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.entity.enums.PaymentMethod;
import com.smartfurniture.entity.enums.PaymentStatus;
import com.smartfurniture.entity.enums.PaymentType;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.CartRepository;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.PaymentRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.repository.StaffRepository;
import com.smartfurniture.repository.VoucherRepository;
import com.smartfurniture.repository.WardRepository;
import com.smartfurniture.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Tính thử và đặt hàng, cho khách trên website và nhân viên tại cửa hàng. */
@Service
@RequiredArgsConstructor
public class OrderService {

    /** Thời gian giữ hàng để khách chuyển khoản. */
    static final int HOLD_MINUTES = 15;

    // Bỏ các ký tự dễ nhìn nhầm như O và 0, I và 1
    private static final String CODE_CHARACTERS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final ApartmentPackageRepository packageRepository;
    private final VoucherRepository voucherRepository;
    private final WardRepository wardRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderPriceService orderPriceService;
    private final OrderStockService orderStockService;
    private final ShippingService shippingService;
    private final InstallSlotService installSlotService;
    private final EventLogService eventLogService;
    private final AuditLogService auditLogService;
    private final OpenRouteServiceClient routeClient;
    private final TransactionTemplate transaction;
    private final ApplicationEventPublisher events;

    public ResponseOrderPreview preview(Long customerId, RequestPreviewOrder form) {
        return preview(customerId, form, () -> cartLines(customerId));
    }

    public ResponseOrderPreview previewAtStore(RequestPreviewStoreOrder form) {
        checkCustomer(form.customerId());
        return preview(form.customerId(), form.order(), () -> orderPriceService.fromRequest(form.items()));
    }

    /** Khách đặt các món trong giỏ. Trả về id của đơn. */
    public Long create(Long customerId, RequestCreateOrder form) {
        return create(customerId, null, form, () -> cartLines(customerId));
    }

    /** Nhân viên lập đơn cho khách tại cửa hàng. */
    public Long createAtStore(RequestCreateStoreOrder form, CurrentUser staff) {
        checkCustomer(form.customerId());
        return create(form.customerId(), staff, form.order(), () -> orderPriceService.fromRequest(form.items()));
    }

    private ResponseOrderPreview preview(Long customerId, RequestPreviewOrder form, Supplier<List<OrderLine>> lines) {
        Route route = routeClient.findRoute(form.lat(), form.lng());
        BigDecimal shippingFee = shippingService.calculateFee(route.distanceKm());
        return transaction.execute(status -> {
            OrderQuote quote = orderPriceService.quote(lines.get(), customerId, form.voucherCode());
            LocalDate earliestDate = shippingService.earliestInstallDate(LocalDate.now(), route);
            boolean dateValid = form.installDate() != null && !form.installDate().isBefore(earliestDate);
            return new ResponseOrderPreview(quote.lines().stream().map(this::toItem).toList(), quote.itemsTotal(),
                    quote.voucherDiscount(), shippingFee, quote.payable().add(shippingFee), quote.depositAmount(),
                    route.distanceKm(), earliestDate,
                    dateValid ? shippingService.estimateArrival(form.installDate(), route) : null,
                    quote.voucherError());
        });
    }

    private Long create(Long customerId, CurrentUser staff, RequestCreateOrder form, Supplier<List<OrderLine>> lines) {
        // Gọi dịch vụ bên ngoài trước khi mở giao dịch, để không giữ khóa trong lúc chờ
        Route route = routeClient.findRoute(form.lat(), form.lng());
        return transaction.execute(status -> {
            // Khóa dòng của khách để bấm đặt hàng hai lần không tạo ra hai đơn hoặc dùng voucher hai lần
            customerRepository.findByIdForUpdate(customerId).orElseThrow();
            return save(customerId, staff, form, lines.get(), route);
        });
    }

    private Long save(Long customerId, CurrentUser staff, RequestCreateOrder form, List<OrderLine> lines, Route route) {
        saveContact(customerRepository.findById(customerId).orElseThrow(), form);
        Ward ward = wardRepository.findById(form.wardCode())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "wardCode", "Không tìm thấy phường, xã"));
        LocalDate earliestDate = shippingService.earliestInstallDate(LocalDate.now(), route);
        if (form.installDate().isBefore(earliestDate)) {
            throw new ApiException(HttpStatus.CONFLICT, "installDate", "Nơi này nhận hàng sớm nhất ngày "
                    + earliestDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ", hãy chọn ngày khác");
        }
        checkAvailable(lines);
        OrderQuote quote = orderPriceService.quote(lines, customerId, form.voucherCode());
        if (quote.voucherError() != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "voucherCode", quote.voucherError());
        }

        Map<Long, Integer> quantities = orderStockService.countProducts(lines);
        if (!orderStockService.takeProducts(quantities)) {
            throw new ApiException(HttpStatus.CONFLICT, "Có sản phẩm vừa hết hàng, hãy xem lại các món đã chọn");
        }
        if (quote.voucher() != null && !orderStockService.takeVoucher(quote.voucher().getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "voucherCode", "Voucher đã hết lượt sử dụng");
        }

        Order order = newOrder(customerId, staff, form, ward, route, quote);
        createPayments(order, form.checkoutMethod(), quote);
        orderRepository.saveAndFlush(order);
        installSlotService.hold(order, form.installDate())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "installDate",
                        "Ngày này không còn đội lắp trống, hãy chọn ngày khác"));
        if (staff == null) {
            cartRepository.findByCustomerId(customerId).ifPresent(cart -> cart.getItems().clear());
        } else {
            auditLogService.write(AuditAction.CREATE_STORE_ORDER, staff, AuditLogService.ORDER, order.getId(), null);
        }
        if (order.getStatus() == OrderStatus.DEPOSITED) {
            eventLogService.writePurchase(order);
            events.publishEvent(OrderChanged.of(order));
        }
        return order.getId();
    }

    // Tài khoản chưa có họ tên, số điện thoại thì phải nhập khi đặt hàng và được lưu lại
    private void saveContact(Customer customer, RequestCreateOrder form) {
        if (customer.getFullName() == null) {
            if (form.customerName() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "customerName", "Hãy nhập họ tên của khách");
            }
            customer.setFullName(form.customerName());
        }
        if (customer.getPhone() == null) {
            if (form.customerPhone() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "customerPhone", "Hãy nhập số điện thoại của khách");
            }
            customer.setPhone(form.customerPhone());
        }
    }

    private void checkAvailable(List<OrderLine> lines) {
        for (OrderLine line : lines) {
            if (!line.isActive()) {
                throw new ApiException(HttpStatus.CONFLICT, line.name() + " đã ngừng bán");
            }
            if (!line.isInStock()) {
                throw new ApiException(HttpStatus.CONFLICT, line.name() + " không đủ số lượng");
            }
        }
    }

    private Order newOrder(Long customerId, CurrentUser staff, RequestCreateOrder form, Ward ward, Route route,
                           OrderQuote quote) {
        boolean prepaid = form.checkoutMethod() == CheckoutMethod.QR || quote.depositAmount().signum() > 0;
        Order order = new Order();
        order.setOrderCode(newOrderCode());
        order.setVerifyCode(newVerifyCode());
        order.setCustomer(customerRepository.getReferenceById(customerId));
        order.setStaff(staff == null ? null : staffRepository.getReferenceById(staff.id()));
        order.setVoucher(quote.voucher() == null ? null : voucherRepository.getReferenceById(quote.voucher().getId()));
        order.setStatus(prepaid ? OrderStatus.PENDING_PAYMENT : OrderStatus.DEPOSITED);
        order.setReceiverName(form.receiverName());
        order.setReceiverPhone(form.receiverPhone());
        order.setAddressText(form.addressText());
        order.setNote(ProductService.blankToNull(form.note()));
        order.setWard(ward);
        order.setLat(form.lat());
        order.setLng(form.lng());
        order.setShippingFee(shippingService.calculateFee(route.distanceKm()));
        order.setEstimatedArrivalAt(shippingService.estimateArrival(form.installDate(), route));
        for (OrderLine line : quote.lines()) {
            order.getItems().add(newItem(order, line));
            if (line.apartmentPackage() != null) {
                addPackageProducts(order, line);
            }
        }
        return orderRepository.save(order);
    }

    private OrderItem newItem(Order order, OrderLine line) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        // Lệnh trừ kho đã làm các entity đọc trước đó hết hiệu lực, nên lấy lại theo id
        item.setProduct(line.product() == null ? null
                : productRepository.getReferenceById(line.product().getId()));
        item.setApartmentPackage(line.apartmentPackage() == null ? null
                : packageRepository.getReferenceById(line.apartmentPackage().getId()));
        item.setQuantity(line.quantity());
        item.setUnitPrice(line.unitPrice());
        item.setDiscountPercent(line.discountPercent());
        item.setVoucherDiscount(line.voucherDiscount());
        item.setLineTotal(line.payable());
        return item;
    }

    // Ghi lại các món trong gói lúc đặt, để sau này sửa gói thì đơn không đổi theo
    private void addPackageProducts(Order order, OrderLine line) {
        ApartmentPackageService.countProducts(line.apartmentPackage()).forEach((productId, quantity) -> {
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(productRepository.getReferenceById(productId));
            item.setApartmentPackage(packageRepository.getReferenceById(line.apartmentPackage().getId()));
            item.setQuantity(quantity * line.quantity());
            item.setVoucherDiscount(null);
            order.getItems().add(item);
        });
    }

    private void createPayments(Order order, CheckoutMethod method, OrderQuote quote) {
        BigDecimal total = quote.payable().add(order.getShippingFee());
        if (method == CheckoutMethod.QR) {
            createPayment(order, PaymentType.FINAL, PaymentMethod.VIETQR, total);
            return;
        }
        if (quote.depositAmount().signum() > 0) {
            createPayment(order, PaymentType.DEPOSIT, PaymentMethod.VIETQR, quote.depositAmount());
        }
        createPayment(order, PaymentType.FINAL, PaymentMethod.CASH, total.subtract(quote.depositAmount()));
    }

    private void createPayment(Order order, PaymentType type, PaymentMethod method, BigDecimal amount) {
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setType(type);
        payment.setMethod(method);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.PENDING);
        if (method == PaymentMethod.VIETQR) {
            payment.setTransferContent(order.getOrderCode());
            payment.setExpiresAt(LocalDateTime.now().plusMinutes(HOLD_MINUTES));
        }
        paymentRepository.save(payment);
    }

    private List<OrderLine> cartLines(Long customerId) {
        List<OrderLine> lines = cartRepository.findByCustomerId(customerId)
                .map(cart -> orderPriceService.fromCart(cart.getItems())).orElse(List.of());
        if (lines.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Giỏ hàng đang trống");
        }
        return lines;
    }

    private void checkCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "customerId", "Không tìm thấy khách hàng");
        }
    }

    // Mã đơn cũng là nội dung chuyển khoản, ví dụ NT261228K7M3P
    private String newOrderCode() {
        String prefix = "NT" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String code;
        do {
            StringBuilder builder = new StringBuilder(prefix);
            for (int i = 0; i < CODE_LENGTH; i++) {
                builder.append(CODE_CHARACTERS.charAt(RANDOM.nextInt(CODE_CHARACTERS.length())));
            }
            code = builder.toString();
        } while (orderRepository.existsByOrderCode(code));
        return code;
    }

    private String newVerifyCode() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private ResponseOrderItem toItem(OrderLine line) {
        Product product = line.product();
        ApartmentPackage item = line.apartmentPackage();
        return new ResponseOrderItem(product == null ? null : product.getId(), item == null ? null : item.getId(),
                line.name(), product == null ? item.getSlug() : product.getSlug(),
                product == null ? item.getImageUrl() : ProductService.firstImage(product),
                line.quantity(), line.unitPrice(), line.discountPercent(), line.lineTotal(), List.of());
    }
}
