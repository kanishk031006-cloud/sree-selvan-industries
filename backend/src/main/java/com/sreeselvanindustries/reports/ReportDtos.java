package com.sreeselvanindustries.reports;

import java.math.BigDecimal;
import java.util.Map;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record BusinessReportOverviewResponse(
            long totalCustomers,
            long totalProducts,
            long totalRawMaterials,
            long lowStockMaterialsCount,
            BigDecimal rawMaterialInventoryValue,
            long totalQuotations,
            long approvedQuotations,
            long totalOrders,
            long activeWorkOrders,
            long totalDeliveries,
            BigDecimal totalBilledRevenue,
            BigDecimal totalGstCollected,
            BigDecimal totalCollectedPayments,
            BigDecimal outstandingReceivables,
            Map<String, Long> ordersByStatus,
            Map<String, Long> workOrdersByStage
    ) {
    }
}
