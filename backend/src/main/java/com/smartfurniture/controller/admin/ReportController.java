package com.smartfurniture.controller.admin;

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
import com.smartfurniture.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import jakarta.validation.constraints.Min;

/** Số liệu cho các biểu đồ trên trang báo cáo. */
@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/revenue")
    List<ResponseRevenueByDate> getRevenue(@Valid @ModelAttribute RequestReportFilter filter) {
        return reportService.getRevenue(filter);
    }

    @GetMapping("/campaigns")
    List<ResponseCampaignResult> getCampaigns(@Valid @ModelAttribute RequestReportFilter filter) {
        return reportService.getCampaigns(filter);
    }

    @GetMapping("/funnel")
    ResponseConversionFunnel getFunnel(@Valid @ModelAttribute RequestReportFilter filter) {
        return reportService.getFunnel(filter);
    }

    @GetMapping("/consulted-items")
    List<ResponseConsultedItem> getMostConsulted(@Valid @ModelAttribute RequestReportFilter filter) {
        return reportService.getMostConsulted(filter);
    }

    @GetMapping("/average-order-value")
    List<ResponseAverageOrderValue> getAverageOrderValue(@Valid @ModelAttribute RequestReportFilter filter) {
        return reportService.getAverageOrderValue(filter);
    }

    @GetMapping("/customer-locations")
    List<ResponseCustomerLocation> getCustomerLocations(@Valid @ModelAttribute RequestReportFilter filter) {
        return reportService.getCustomerLocations(filter);
    }

    @GetMapping("/traffic")
    List<ResponseTrafficResult> getTraffic(@Valid @ModelAttribute RequestReportFilter filter) {
        return reportService.getTraffic(filter);
    }

    @GetMapping("/orders")
    ResponsePage<ResponseOrderSummary> getOrders(@Valid @ModelAttribute RequestReportFilter filter,
                                                 @RequestParam(required = false) Integer campaignId,
                                                 @RequestParam(required = false) ApartmentType apartmentType,
                                                 @RequestParam(defaultValue = "0") @Min(0) int page) {
        return reportService.getOrders(filter, campaignId, apartmentType, page);
    }
}
