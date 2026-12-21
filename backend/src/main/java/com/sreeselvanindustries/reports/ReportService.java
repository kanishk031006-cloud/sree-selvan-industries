package com.sreeselvanindustries.reports;

import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.deliveries.DeliveryRepository;
import com.sreeselvanindustries.inventory.InventoryEntity;
import com.sreeselvanindustries.inventory.InventoryRepository;
import com.sreeselvanindustries.inventory.MaterialEntity;
import com.sreeselvanindustries.inventory.MaterialRepository;
import com.sreeselvanindustries.invoices.InvoiceEntity;
import com.sreeselvanindustries.invoices.InvoiceRepository;
import com.sreeselvanindustries.orders.OrderEntity;
import com.sreeselvanindustries.orders.OrderRepository;
import com.sreeselvanindustries.production.WorkOrderEntity;
import com.sreeselvanindustries.production.WorkOrderRepository;
import com.sreeselvanindustries.products.ProductRepository;
import com.sreeselvanindustries.quotations.QuotationEntity;
import com.sreeselvanindustries.quotations.QuotationRepository;
import com.sreeselvanindustries.reports.ReportDtos.BusinessReportOverviewResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final MaterialRepository materialRepository;
    private final InventoryRepository inventoryRepository;
    private final QuotationRepository quotationRepository;
    private final OrderRepository orderRepository;
    private final WorkOrderRepository workOrderRepository;
    private final InvoiceRepository invoiceRepository;
    private final DeliveryRepository deliveryRepository;

    public ReportService(
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            MaterialRepository materialRepository,
            InventoryRepository inventoryRepository,
            QuotationRepository quotationRepository,
            OrderRepository orderRepository,
            WorkOrderRepository workOrderRepository,
            InvoiceRepository invoiceRepository,
            DeliveryRepository deliveryRepository
    ) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.materialRepository = materialRepository;
        this.inventoryRepository = inventoryRepository;
        this.quotationRepository = quotationRepository;
        this.orderRepository = orderRepository;
        this.workOrderRepository = workOrderRepository;
        this.invoiceRepository = invoiceRepository;
        this.deliveryRepository = deliveryRepository;
    }

    @Transactional(readOnly = true)
    public BusinessReportOverviewResponse getOverview() {
        List<MaterialEntity> materials = materialRepository.findAll().stream()
                .filter(m -> m.getDeletedAt() == null && m.isActive())
                .toList();
        long lowStockCount = 0;
        BigDecimal inventoryValue = BigDecimal.ZERO;
        for (MaterialEntity m : materials) {
            BigDecimal avail = inventoryRepository.findByMaterialId(m.getId())
                    .map(InventoryEntity::getAvailableStock)
                    .orElse(BigDecimal.ZERO);
            if (avail.compareTo(m.getMinimumStock()) <= 0) {
                lowStockCount++;
            }
            inventoryValue = inventoryValue.add(avail.multiply(m.getLastPurchaseRate()));
        }

        List<QuotationEntity> quotations = quotationRepository.findAll();
        long approvedQuotes = quotations.stream()
                .filter(q -> "APPROVED".equals(q.getStatus()) || "ACCEPTED".equals(q.getStatus()))
                .count();

        List<OrderEntity> orders = orderRepository.findAll();
        Map<String, Long> ordersByStatus = new LinkedHashMap<>();
        for (OrderEntity o : orders) {
            ordersByStatus.merge(o.getStatus(), 1L, Long::sum);
        }

        List<WorkOrderEntity> workOrders = workOrderRepository.findAll();
        Map<String, Long> workOrdersByStage = new LinkedHashMap<>();
        long activeWoCount = 0;
        for (WorkOrderEntity wo : workOrders) {
            workOrdersByStage.merge(wo.getCurrentStage(), 1L, Long::sum);
            if (!"READY_FOR_DELIVERY".equals(wo.getCurrentStage())) {
                activeWoCount++;
            }
        }

        List<InvoiceEntity> invoices = invoiceRepository.findAll();
        BigDecimal totalBilled = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        for (InvoiceEntity i : invoices) {
            totalBilled = totalBilled.add(i.getTotalAmount());
            totalGst = totalGst.add(i.getTotalGstAmount());
            totalPaid = totalPaid.add(i.getTotalPaid());
            totalOutstanding = totalOutstanding.add(i.getOutstandingBalance());
        }

        long activeProducts = productRepository.findAll().stream()
                .filter(p -> p.getDeletedAt() == null && p.isActive())
                .count();

        return new BusinessReportOverviewResponse(
                customerRepository.countByDeletedAtIsNull(),
                activeProducts,
                materials.size(),
                lowStockCount,
                inventoryValue.setScale(2, RoundingMode.HALF_UP),
                quotations.size(),
                approvedQuotes,
                orders.size(),
                activeWoCount,
                deliveryRepository.count(),
                totalBilled.setScale(2, RoundingMode.HALF_UP),
                totalGst.setScale(2, RoundingMode.HALF_UP),
                totalPaid.setScale(2, RoundingMode.HALF_UP),
                totalOutstanding.setScale(2, RoundingMode.HALF_UP),
                ordersByStatus,
                workOrdersByStage
        );
    }
}
