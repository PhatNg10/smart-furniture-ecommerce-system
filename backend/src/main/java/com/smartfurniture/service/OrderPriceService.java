package com.smartfurniture.service;

import com.smartfurniture.dto.common.RequestItem;
import com.smartfurniture.entity.ApartmentPackage;
import com.smartfurniture.entity.CartItem;
import com.smartfurniture.entity.Product;
import com.smartfurniture.entity.Voucher;
import com.smartfurniture.entity.VoucherPolicy;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.OrderRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Tính tiền từng món, giảm giá, voucher và tiền cọc. Dùng chung cho giỏ hàng, tính thử và đặt hàng. */
@Service
@RequiredArgsConstructor
public class OrderPriceService {

    private static final int DEPOSIT_PERCENT = 10;
    // Tổng phần trăm giảm giá và voucher không được vượt mức này
    private static final int MAX_DISCOUNT_PERCENT = 95;

    private final PriceService priceService;
    private final ProductRepository productRepository;
    private final ApartmentPackageRepository packageRepository;
    private final VoucherRepository voucherRepository;
    private final OrderRepository orderRepository;

    /** Tính giá các món trong giỏ, chưa áp voucher. */
    public List<OrderLine> fromCart(List<CartItem> items) {
        return calculate(items.stream()
                .map(item -> new Choice(item.getProduct(), item.getApartmentPackage(), item.getQuantity()))
                .toList());
    }

    /** Tính giá các món nhân viên chọn cho khách, chưa áp voucher. */
    public List<OrderLine> fromRequest(List<RequestItem> items) {
        // Món trong gói được tìm lại theo mã gói, nên mỗi gói chỉ được có một dòng trong đơn
        if (items.stream().map(item -> Arrays.asList(item.productId(), item.packageId())).distinct().count() < items.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "items", "Mỗi món chỉ chọn một lần, hãy sửa số lượng");
        }
        return calculate(items.stream().map(item -> new Choice(
                item.productId() == null ? null : productRepository.findById(item.productId())
                        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "items", "Không tìm thấy sản phẩm")),
                item.packageId() == null ? null : packageRepository.findById(item.packageId())
                        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "items", "Không tìm thấy gói căn hộ")),
                item.quantity())).toList());
    }

    /** Áp voucher rồi tính tổng tiền hàng và tiền cọc. */
    public OrderQuote quote(List<OrderLine> lines, Long customerId, String voucherCode) {
        String code = ProductService.blankToNull(voucherCode);
        if (code == null) {
            return newQuote(lines, null, null);
        }
        Voucher voucher = findVoucher(code.toUpperCase(Locale.ROOT));
        String error = checkVoucher(voucher, customerId, lines);
        return error == null
                ? newQuote(applyVoucher(lines, voucher), voucher, null)
                : newQuote(lines, null, error);
    }

    private List<OrderLine> calculate(List<Choice> choices) {
        Map<Long, Integer> productDiscounts = priceService.findProductDiscounts(choices.stream()
                .map(Choice::product).filter(Objects::nonNull).map(Product::getId).toList());
        Map<Integer, Integer> packageDiscounts = priceService.findPackageDiscounts(choices.stream()
                .map(Choice::apartmentPackage).filter(Objects::nonNull).map(ApartmentPackage::getId).toList());
        return choices.stream().map(choice -> {
            boolean isProduct = choice.product() != null;
            BigDecimal unitPrice = isProduct
                    ? choice.product().getPrice()
                    : choice.apartmentPackage().getPackagePrice();
            int discount = isProduct
                    ? productDiscounts.getOrDefault(choice.product().getId(), 0)
                    : packageDiscounts.getOrDefault(choice.apartmentPackage().getId(), 0);
            BigDecimal lineTotal = priceService.salePrice(unitPrice, discount)
                    .multiply(BigDecimal.valueOf(choice.quantity()));
            return new OrderLine(choice.product(), choice.apartmentPackage(), choice.quantity(),
                    unitPrice, discount, lineTotal, BigDecimal.ZERO);
        }).toList();
    }

    // Nhiều voucher cùng mã thì lấy cái đang bật và chưa hết hạn, không có thì lấy cái mới nhất
    private Voucher findVoucher(String code) {
        List<Voucher> vouchers = voucherRepository.findByCodeOrderByIdDesc(code);
        LocalDateTime now = LocalDateTime.now();
        return vouchers.stream().filter(voucher -> voucher.isActive() && voucher.getEndAt().isAfter(now)).findFirst()
                .orElse(vouchers.isEmpty() ? null : vouchers.getFirst());
    }

    /** Trả về lý do không dùng được voucher, để trống nếu dùng được. */
    private String checkVoucher(Voucher voucher, Long customerId, List<OrderLine> lines) {
        LocalDateTime now = LocalDateTime.now();
        if (voucher == null || !voucher.isActive()) {
            return "Mã voucher không tồn tại hoặc đã bị tắt";
        }
        if (now.isBefore(voucher.getStartAt())) {
            return "Voucher chưa đến thời gian sử dụng";
        }
        if (!now.isBefore(voucher.getEndAt())) {
            return "Voucher đã hết hạn";
        }
        if (voucher.getUsedCount() >= voucher.getUsageLimit()) {
            return "Voucher đã hết lượt sử dụng";
        }
        VoucherPolicy policy = voucher.getPolicy();
        if (sum(lines).compareTo(policy.getMinOrderValue()) < 0) {
            return "Đơn hàng chưa đạt giá trị tối thiểu " + formatMoney(policy.getMinOrderValue());
        }
        if (lines.stream().noneMatch(line -> isInScope(line, policy))) {
            return "Voucher không áp dụng cho các món trong đơn";
        }
        if (orderRepository.hasUsedVoucher(customerId, voucher.getId())) {
            return "Voucher này đã được dùng cho một đơn khác";
        }
        return null;
    }

    // Chính sách có loại sản phẩm thì chỉ giảm cho sản phẩm thuộc loại đó, không giảm cho gói
    private boolean isInScope(OrderLine line, VoucherPolicy policy) {
        return policy.getProductType() == null
                || (line.product() != null && line.product().getType() == policy.getProductType());
    }

    private List<OrderLine> applyVoucher(List<OrderLine> lines, Voucher voucher) {
        VoucherPolicy policy = voucher.getPolicy();
        List<OrderLine> result = lines.stream()
                .map(line -> isInScope(line, policy)
                        ? line.withVoucherDiscount(voucherDiscount(line, voucher.getDiscountPercent()))
                        : line)
                .toList();
        BigDecimal max = policy.getMaxDiscountAmount();
        return max == null || sumVoucherDiscount(result).compareTo(max) <= 0 ? result : limitDiscount(result, max);
    }

    // Phần trăm voucher cộng dồn với phần trăm giảm giá, tính trên giá gốc
    private BigDecimal voucherDiscount(OrderLine line, int voucherPercent) {
        int percent = Math.max(line.discountPercent(),
                Math.min(line.discountPercent() + voucherPercent, MAX_DISCOUNT_PERCENT));
        return line.lineTotal().subtract(priceService.salePrice(line.unitPrice(), percent)
                .multiply(BigDecimal.valueOf(line.quantity())));
    }

    // Voucher vượt mức giảm tối đa: chia mức tối đa cho từng món theo tỷ lệ, món cuối nhận phần lẻ do làm tròn
    private List<OrderLine> limitDiscount(List<OrderLine> lines, BigDecimal max) {
        BigDecimal total = sumVoucherDiscount(lines);
        int last = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).voucherDiscount().signum() > 0) {
                last = i;
            }
        }
        BigDecimal left = max;
        List<OrderLine> result = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            OrderLine line = lines.get(i);
            BigDecimal share = i == last
                    ? left
                    : line.voucherDiscount().multiply(max).divide(total, 0, RoundingMode.DOWN);
            left = left.subtract(share);
            result.add(line.withVoucherDiscount(share));
        }
        return result;
    }

    private OrderQuote newQuote(List<OrderLine> lines, Voucher voucher, String voucherError) {
        BigDecimal depositBase = lines.stream().filter(OrderLine::isDepositRequired).map(OrderLine::payable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OrderQuote(lines, sum(lines), sumVoucherDiscount(lines),
                priceService.percentOf(depositBase, DEPOSIT_PERCENT),
                voucher, voucherError);
    }

    private BigDecimal sumVoucherDiscount(List<OrderLine> lines) {
        return lines.stream().map(OrderLine::voucherDiscount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal sum(List<OrderLine> lines) {
        return lines.stream().map(OrderLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static String formatMoney(BigDecimal amount) {
        return String.format(Locale.GERMANY, "%,d đ", amount.longValue());
    }

    private record Choice(Product product, ApartmentPackage apartmentPackage, int quantity) {
    }
}
