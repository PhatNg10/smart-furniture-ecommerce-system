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
        Voucher voucher = voucherRepository.findByCode(code.toUpperCase(Locale.ROOT)).orElse(null);
        String error = checkVoucher(voucher, customerId, lines);
        return error == null
                ? newQuote(applyVoucher(lines, voucher.getPolicy()), voucher, null)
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
                    unitPrice, discount, lineTotal);
        }).toList();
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

    private List<OrderLine> applyVoucher(List<OrderLine> lines, VoucherPolicy policy) {
        List<OrderLine> result = new ArrayList<>();
        for (OrderLine line : lines) {
            if (isInScope(line, policy)) {
                int percent = Math.max(line.discountPercent(),
                        Math.min(line.discountPercent() + policy.getDiscountPercent(), MAX_DISCOUNT_PERCENT));
                BigDecimal lineTotal = priceService.salePrice(line.unitPrice(), percent)
                        .multiply(BigDecimal.valueOf(line.quantity()));
                result.add(line.withPrice(percent, lineTotal));
            } else {
                result.add(line);
            }
        }
        BigDecimal reduced = sum(lines).subtract(sum(result));
        BigDecimal max = policy.getMaxDiscountAmount();
        return max == null || reduced.compareTo(max) <= 0 ? result : limitDiscount(lines, result, reduced, max);
    }

    // Voucher vượt mức giảm tối đa: chia mức tối đa cho từng món theo tỷ lệ, món cuối nhận phần lẻ do làm tròn
    private List<OrderLine> limitDiscount(List<OrderLine> before, List<OrderLine> after,
                                          BigDecimal reduced, BigDecimal max) {
        int last = 0;
        for (int i = 0; i < before.size(); i++) {
            if (before.get(i).lineTotal().compareTo(after.get(i).lineTotal()) > 0) {
                last = i;
            }
        }
        BigDecimal left = max;
        List<OrderLine> result = new ArrayList<>();
        for (int i = 0; i < before.size(); i++) {
            OrderLine line = before.get(i);
            BigDecimal lineReduced = line.lineTotal().subtract(after.get(i).lineTotal());
            BigDecimal share = i == last
                    ? left
                    : lineReduced.multiply(max).divide(reduced, 0, RoundingMode.DOWN);
            left = left.subtract(share);
            BigDecimal lineTotal = line.lineTotal().subtract(share);
            result.add(line.withPrice(realPercent(line, lineTotal), lineTotal));
        }
        return result;
    }

    // Phần trăm giảm thật sau khi bị chặn ở mức tối đa, làm tròn để hiện trên đơn
    private int realPercent(OrderLine line, BigDecimal lineTotal) {
        BigDecimal original = line.unitPrice().multiply(BigDecimal.valueOf(line.quantity()));
        if (original.signum() == 0) {
            return 0;
        }
        return original.subtract(lineTotal).multiply(BigDecimal.valueOf(100))
                .divide(original, 0, RoundingMode.HALF_UP).intValue();
    }

    private OrderQuote newQuote(List<OrderLine> lines, Voucher voucher, String voucherError) {
        BigDecimal depositBase = sum(lines.stream().filter(OrderLine::isDepositRequired).toList());
        return new OrderQuote(lines, sum(lines), priceService.percentOf(depositBase, DEPOSIT_PERCENT),
                voucher, voucherError);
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
