package com.smartfurniture.service;

import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.OrderItem;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Trừ và trả lại hàng, voucher của đơn.
 * Các lệnh cập nhật ở đây làm entity đã đọc trước đó hết hiệu lực, nơi gọi phải đọc lại sau khi dùng.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class OrderStockService {

    private final ProductRepository productRepository;
    private final VoucherRepository voucherRepository;

    /** Đổi các món thành số lượng từng sản phẩm. Xếp theo id để hai đơn cùng lúc không chờ khóa của nhau. */
    public Map<Long, Integer> countProducts(Iterable<OrderLine> lines) {
        Map<Long, Integer> quantities = new TreeMap<>();
        for (OrderLine line : lines) {
            if (line.product() != null) {
                quantities.merge(line.product().getId(), line.quantity(), Integer::sum);
            } else {
                ApartmentPackageService.countProducts(line.apartmentPackage()).forEach((id, quantity) ->
                        quantities.merge(id, quantity * line.quantity(), Integer::sum));
            }
        }
        return quantities;
    }

    public Map<Long, Integer> countProducts(Order order) {
        return countProducts(order.getItems().stream().map(this::toLine).toList());
    }

    /** Trừ kho. Nếu một sản phẩm không đủ thì trả lại những sản phẩm đã trừ và trả về false. */
    public boolean takeProducts(Map<Long, Integer> quantities) {
        Map<Long, Integer> taken = new HashMap<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            if (productRepository.changeStock(entry.getKey(), -entry.getValue()) == 0) {
                giveBackProducts(taken);
                return false;
            }
            taken.put(entry.getKey(), entry.getValue());
        }
        return true;
    }

    public void giveBackProducts(Map<Long, Integer> quantities) {
        new TreeMap<>(quantities).forEach(productRepository::changeStock);
    }

    public boolean takeVoucher(Integer voucherId) {
        return voucherRepository.useOnce(voucherId) == 1;
    }

    public void giveBackVoucher(Integer voucherId) {
        voucherRepository.giveBackOnce(voucherId);
    }

    private OrderLine toLine(OrderItem item) {
        return new OrderLine(item.getProduct(), item.getApartmentPackage(), item.getQuantity(), item.getUnitPrice(),
                item.getDiscountPercent(), item.getLineTotal().add(item.getVoucherDiscount()),
                item.getVoucherDiscount());
    }
}
