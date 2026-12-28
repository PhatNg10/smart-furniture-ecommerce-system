package com.smartfurniture.service;

import com.smartfurniture.dto.eventlog.RequestTrackEvent;
import com.smartfurniture.entity.EventLog;
import com.smartfurniture.entity.Order;
import com.smartfurniture.entity.enums.DeviceType;
import com.smartfurniture.entity.enums.EventName;
import com.smartfurniture.repository.ApartmentPackageRepository;
import com.smartfurniture.repository.CustomerRepository;
import com.smartfurniture.repository.EventLogRepository;
import com.smartfurniture.repository.ProductRepository;
import com.smartfurniture.security.CurrentUser;
import com.smartfurniture.security.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Ghi hành vi của người xem website để làm báo cáo quảng cáo. */
@Service
@RequiredArgsConstructor
public class EventLogService {

    private final EventLogRepository eventLogRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ApartmentPackageRepository packageRepository;

    /** Ghi hành vi do giao diện gửi về. Nhân viên và quản trị viên xem website thì không ghi. */
    @Transactional
    public void track(RequestTrackEvent form, CurrentUser user, String userAgent, String ipAddress) {
        if (user != null && user.role() != UserRole.CUSTOMER) {
            return;
        }
        EventLog event = new EventLog();
        event.setSessionId(form.sessionId());
        event.setCustomer(user == null ? null : customerRepository.getReferenceById(user.id()));
        event.setEventName(form.eventName());
        event.setPageUrl(cut(form.pageUrl(), 255));
        // Sản phẩm hoặc gói không tồn tại thì vẫn ghi hành vi, chỉ bỏ trống ô đó
        event.setProduct(form.productId() == null ? null : productRepository.findById(form.productId()).orElse(null));
        event.setApartmentPackage(form.packageId() == null
                ? null : packageRepository.findById(form.packageId()).orElse(null));
        event.setUtmSource(cut(form.utmSource(), 50));
        event.setUtmCampaign(cut(form.utmCampaign(), 100));
        event.setReferrer(cut(form.referrer(), 255));
        event.setDeviceType(findDevice(userAgent));
        event.setIpAddress(ipAddress);
        eventLogRepository.save(event);
    }

    /**
     * Ghi lượt mua khi đơn đã được đặt thành công. Nguồn quảng cáo lấy theo lần xem website gần nhất của khách.
     * Đơn lập tại cửa hàng không đến từ website nên không ghi.
     */
    @Transactional
    public void writePurchase(Order order) {
        if (order.getStaff() != null) {
            return;
        }
        EventLog last = eventLogRepository.findFirstByCustomerIdOrderByIdDesc(order.getCustomer().getId()).orElse(null);
        EventLog event = new EventLog();
        event.setCustomer(order.getCustomer());
        event.setOrder(order);
        event.setEventName(EventName.PURCHASE);
        event.setPageUrl("/checkout");
        event.setSessionId(last == null ? order.getOrderCode() : last.getSessionId());
        event.setDeviceType(last == null ? DeviceType.DESKTOP : last.getDeviceType());
        event.setIpAddress(last == null ? "" : last.getIpAddress());
        if (last != null) {
            event.setUtmSource(last.getUtmSource());
            event.setUtmCampaign(last.getUtmCampaign());
            event.setReferrer(last.getReferrer());
        }
        eventLogRepository.save(event);
    }

    // Đoán loại thiết bị từ thông tin trình duyệt gửi kèm mỗi yêu cầu
    private DeviceType findDevice(String userAgent) {
        String text = userAgent == null ? "" : userAgent.toLowerCase(Locale.ROOT);
        boolean androidTablet = text.contains("android") && !text.contains("mobile");
        if (text.contains("ipad") || text.contains("tablet") || androidTablet) {
            return DeviceType.TABLET;
        }
        return text.contains("mobi") ? DeviceType.MOBILE : DeviceType.DESKTOP;
    }

    private String cut(String text, int maxLength) {
        String clean = ProductService.blankToNull(text);
        return clean == null || clean.length() <= maxLength ? clean : clean.substring(0, maxLength);
    }
}
