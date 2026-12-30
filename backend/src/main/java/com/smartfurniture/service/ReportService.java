package com.smartfurniture.service;

import com.smartfurniture.dto.campaign.ResponseCampaignResult;
import com.smartfurniture.dto.common.ResponsePage;
import com.smartfurniture.dto.order.ResponseOrderSummary;
import com.smartfurniture.dto.report.RequestReportFilter;
import com.smartfurniture.dto.report.ResponseAverageOrderValue;
import com.smartfurniture.dto.report.ResponseConsultedItem;
import com.smartfurniture.dto.report.ResponseConversionFunnel;
import com.smartfurniture.dto.report.ResponseCustomerLocation;
import com.smartfurniture.dto.report.ResponseRevenueByDate;
import com.smartfurniture.dto.report.ResponseTrafficResult;
import com.smartfurniture.entity.enums.ApartmentType;
import com.smartfurniture.entity.enums.DeviceType;
import com.smartfurniture.entity.enums.OrderStatus;
import com.smartfurniture.exception.ApiException;
import com.smartfurniture.repository.CampaignRepository;
import com.smartfurniture.repository.ChatSessionRepository;
import com.smartfurniture.repository.EventLogRepository;
import com.smartfurniture.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Số liệu cho trang báo cáo của quản trị viên. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private static final int MAX_YEARS = 5;
    private static final int TOP_CONSULTED = 10;
    private static final int PAGE_SIZE = 20;
    private final OrderRepository orderRepository;
    private final CampaignRepository campaignRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final EventLogRepository eventLogRepository;
    private final OrderDetailService orderDetailService;
    /** Doanh thu từng ngày. Ngày không có đơn vẫn có dòng bằng 0 để biểu đồ không bị đứt. */
    public List<ResponseRevenueByDate> getRevenue(RequestReportFilter filter) {
        Map<LocalDate, ResponseRevenueByDate> results = orderRepository
                .findRevenueByDate(from(filter), to(filter), filter.productType(), filter.channel()).stream()
                .collect(Collectors.toMap(ResponseRevenueByDate::date, Function.identity()));
        return filter.fromDate().datesUntil(filter.toDate().plusDays(1))
                .map(date -> results.getOrDefault(date, new ResponseRevenueByDate(date, 0, BigDecimal.ZERO)))
                .toList();
    }

    public List<ResponseCampaignResult> getCampaigns(RequestReportFilter filter) {
        return campaignRepository.findResults(filter.fromDate(), filter.toDate().plusDays(1),
                from(filter), to(filter), filter.productType(), filter.channel());
    }

    /** Phễu tính trên các khách mở chat trong khoảng thời gian đang xem. */
    public ResponseConversionFunnel getFunnel(RequestReportFilter filter) {
        LocalDateTime from = from(filter);
        LocalDateTime to = to(filter);
        return new ResponseConversionFunnel(
                chatSessionRepository.countCustomersOpenedChat(from, to, filter.productType(), filter.channel()),
                chatSessionRepository.countCustomersConsulted(from, to, filter.productType(), filter.channel()),
                chatSessionRepository.countCustomersOrderedAfterChat(from, to, EnumSet.of(OrderStatus.DEPOSITED,
                        OrderStatus.CONFIRMED, OrderStatus.DELIVERING, OrderStatus.COMPLETED, OrderStatus.RETURNED),
                        filter.productType(), filter.channel()),
                chatSessionRepository.countCustomersOrderedAfterChat(from, to, EnumSet.of(OrderStatus.COMPLETED),
                        filter.productType(), filter.channel()));
    }

    public List<ResponseConsultedItem> getMostConsulted(RequestReportFilter filter) {
        return chatSessionRepository.findMostConsulted(from(filter), to(filter), filter.productType(),
                filter.channel(), Limit.of(TOP_CONSULTED));
    }

    /** Chỉ tính đơn có mua gói nên không lọc theo loại sản phẩm. */
    public List<ResponseAverageOrderValue> getAverageOrderValue(RequestReportFilter filter) {
        return orderRepository.findAverageValueByApartmentType(from(filter), to(filter), filter.channel()).stream()
                .map(item -> new ResponseAverageOrderValue(item.apartmentType(), item.orderCount(),
                        item.averageValue().setScale(0, RoundingMode.HALF_UP)))
                .toList();
    }

    public List<ResponseCustomerLocation> getCustomerLocations(RequestReportFilter filter) {
        return orderRepository.findCustomerLocations(from(filter), to(filter), filter.productType(), filter.channel());
    }

    /** Lượt truy cập website theo ngày, nguồn và thiết bị. Không lọc theo loại sản phẩm. */
    public List<ResponseTrafficResult> getTraffic(RequestReportFilter filter) {
        String channel = filter.channel() == null ? null : filter.channel().name();
        return eventLogRepository.findTraffic(from(filter), to(filter), channel).stream()
                .map(row -> new ResponseTrafficResult(row.getVisitDate(), row.getSource(),
                        DeviceType.valueOf(row.getDeviceType()), row.getVisitCount(), row.getPageCount(),
                        row.getViewedCount(), row.getCartCount(), row.getCheckoutCount(), row.getPurchaseCount(),
                        row.getOrderCount(), row.getRevenue()))
                .toList();
    }

    /** Các đơn hoàn tất nằm sau một điểm trên biểu đồ, để bấm vào biểu đồ là xem được từng đơn. */
    public ResponsePage<ResponseOrderSummary> getOrders(RequestReportFilter filter, Integer campaignId,
                                                        ApartmentType apartmentType, int page) {
        return orderDetailService.toPage(orderRepository.findCompleted(from(filter), to(filter), filter.productType(),
                filter.channel(), campaignId, apartmentType,
                PageRequest.of(page, PAGE_SIZE, Sort.by("completedAt", "id").descending())));
    }
    private LocalDateTime from(RequestReportFilter filter) {
        // Mỗi năm tính 366 ngày, để kỳ trước dài bằng kỳ đang xem cũng không vượt giới hạn vì năm nhuận
        if (ChronoUnit.DAYS.between(filter.fromDate(), filter.toDate()) >= MAX_YEARS * 366) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "toDate", "Chỉ xem được tối đa " + MAX_YEARS + " năm");
        }
        return filter.fromDate().atStartOfDay();
    }

    // Lấy hết ngày cuối nên mốc kết thúc là đầu ngày hôm sau
    private LocalDateTime to(RequestReportFilter filter) {
        return filter.toDate().plusDays(1).atStartOfDay();
    }
}
