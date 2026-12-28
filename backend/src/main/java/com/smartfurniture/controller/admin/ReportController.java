package com.smartfurniture.controller.admin;

import com.smartfurniture.dto.campaign.ResponseCampaignResult;
import com.smartfurniture.dto.report.RequestReportFilter;
import com.smartfurniture.dto.report.ResponseAverageOrderValue;
import com.smartfurniture.dto.report.ResponseConsultedItem;
import com.smartfurniture.dto.report.ResponseConversionFunnel;
import com.smartfurniture.dto.report.ResponseCustomerLocation;
import com.smartfurniture.dto.report.ResponseRevenueByDate;
import com.smartfurniture.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
}
