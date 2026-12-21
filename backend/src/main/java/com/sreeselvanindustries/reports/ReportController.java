package com.sreeselvanindustries.reports;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.reports.ReportDtos.BusinessReportOverviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports & Analytics", description = "Live database-driven financial, GST, inventory, and production metrics")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT')")
    @Operation(summary = "Get aggregated ERP analytics overview across catalog, inventory, orders, GST invoices, and deliveries")
    public ResponseEntity<ApiResponse<BusinessReportOverviewResponse>> overview() {
        return ResponseEntity.ok(ApiResponse.ok("Business analytics overview retrieved", reportService.getOverview()));
    }
}
