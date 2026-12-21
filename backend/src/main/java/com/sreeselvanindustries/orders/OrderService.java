package com.sreeselvanindustries.orders;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.inventory.InventoryDtos.StockAdjustmentRequest;
import com.sreeselvanindustries.inventory.InventoryService;
import com.sreeselvanindustries.inventory.MaterialEntity;
import com.sreeselvanindustries.inventory.MaterialRepository;
import com.sreeselvanindustries.inventory.StockTransactionType;
import com.sreeselvanindustries.notifications.NotificationService;
import com.sreeselvanindustries.orders.OrderDtos.AllocateMaterialRequest;
import com.sreeselvanindustries.orders.OrderDtos.CreateOrderFromQuotationRequest;
import com.sreeselvanindustries.orders.OrderDtos.MaterialAllocationResponse;
import com.sreeselvanindustries.orders.OrderDtos.OrderItemResponse;
import com.sreeselvanindustries.orders.OrderDtos.OrderResponse;
import com.sreeselvanindustries.production.ProductionTaskEntity;
import com.sreeselvanindustries.production.ProductionTaskRepository;
import com.sreeselvanindustries.production.WorkOrderEntity;
import com.sreeselvanindustries.production.WorkOrderRepository;
import com.sreeselvanindustries.quotations.QuotationEntity;
import com.sreeselvanindustries.quotations.QuotationItemEntity;
import com.sreeselvanindustries.quotations.QuotationItemRepository;
import com.sreeselvanindustries.quotations.QuotationRepository;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final Set<String> VALID_ORDER_STATUSES = Set.of(
            "ORDER_CONFIRMED", "PENDING_APPROVAL", "MATERIAL_PREPARATION",
            "CUTTING", "WELDING", "FINISHING", "QUALITY_CHECKING",
            "PRODUCTION_COMPLETED", "READY_FOR_DELIVERY",
            "DISPATCHED", "DELIVERED", "COMPLETED", "CANCELLED"
    );

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final MaterialAllocationRepository allocationRepository;
    private final QuotationRepository quotationRepository;
    private final QuotationItemRepository quotationItemRepository;
    private final WorkOrderRepository workOrderRepository;
    private final ProductionTaskRepository taskRepository;
    private final CustomerRepository customerRepository;
    private final MaterialRepository materialRepository;
    private final InventoryService inventoryService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            MaterialAllocationRepository allocationRepository,
            QuotationRepository quotationRepository,
            QuotationItemRepository quotationItemRepository,
            WorkOrderRepository workOrderRepository,
            ProductionTaskRepository taskRepository,
            CustomerRepository customerRepository,
            MaterialRepository materialRepository,
            InventoryService inventoryService,
            AuditService auditService,
            NotificationService notificationService
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.allocationRepository = allocationRepository;
        this.quotationRepository = quotationRepository;
        this.quotationItemRepository = quotationItemRepository;
        this.workOrderRepository = workOrderRepository;
        this.taskRepository = taskRepository;
        this.customerRepository = customerRepository;
        this.materialRepository = materialRepository;
        this.inventoryService = inventoryService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(SecurityUserPrincipal principal) {
        List<OrderEntity> orders;
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT", "STOREKEEPER", "PRODUCTION_SUPERVISOR", "SUPERVISOR")) {
            orders = orderRepository.findAllByOrderByCreatedAtDesc();
        } else {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            orders = orderRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        }
        return orders.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID id, SecurityUserPrincipal principal) {
        OrderEntity order = findOrderOrThrow(id);
        enforceAccess(order, principal);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse createFromQuotation(
            UUID quotationId,
            CreateOrderFromQuotationRequest req,
            SecurityUserPrincipal actor
    ) {
        if (orderRepository.existsByQuotationId(quotationId)) {
            throw new ConflictException("An order already exists for this quotation");
        }
        QuotationEntity quote = quotationRepository.findById(quotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found"));
        enforceQuoteOrderAccess(quote, actor);

        if (!"APPROVED".equals(quote.getStatus()) && !"ACCEPTED".equals(quote.getStatus())) {
            throw new BusinessRuleException("Quotation must be APPROVED or ACCEPTED before converting to an order");
        }

        if ("APPROVED".equals(quote.getStatus())) {
            quote.setStatus("ACCEPTED");
            quote.setCustomerRespondedAt(Instant.now());
            quotationRepository.save(quote);
        }

        OrderEntity order = new OrderEntity();
        order.setOrderNumber(CodeGenerator.nextCode("ORD"));
        order.setQuotationId(quote.getId());
        order.setCustomerId(quote.getCustomerId());
        order.setProjectId(quote.getProjectId());
        order.setDeliveryAddressId(quote.getDeliveryAddressId());
        order.setStatus("ORDER_CONFIRMED");
        order.setOrderDate(Instant.now());
        order.setExpectedDeliveryDate(req != null && req.expectedDeliveryDate() != null
                ? req.expectedDeliveryDate()
                : LocalDate.now().plusDays(12));
        order.setSubtotalAmount(quote.getSubtotalAmount());
        order.setDiscountAmount(quote.getDiscountAmount());
        order.setGstAmount(quote.getGstAmount());
        order.setTotalAmount(quote.getTotalAmount());
        order.setAcceptedQuotationSnapshot(Map.of(
                "quotationNumber", quote.getQuotationNumber(),
                "versionNumber", quote.getVersionNumber(),
                "totalAmount", quote.getTotalAmount()
        ));
        order.setCustomerNotes(req != null && req.customerNotes() != null ? req.customerNotes() : quote.getCustomerNotes());
        order.setApprovedBy(actor.getUserId());
        order.setApprovedAt(Instant.now());

        OrderEntity savedOrder = orderRepository.save(order);
        List<QuotationItemEntity> quoteItems = quotationItemRepository.findByQuotationIdOrderByCreatedAtAsc(quote.getId());
        for (QuotationItemEntity qi : quoteItems) {
            OrderItemEntity oi = new OrderItemEntity();
            oi.setOrderId(savedOrder.getId());
            oi.setQuotationItemId(qi.getId());
            oi.setProductId(qi.getProductId());
            oi.setItemName(qi.getItemName());
            oi.setDescription(qi.getDescription());
            oi.setWidthFt(qi.getWidthFt());
            oi.setHeightFt(qi.getHeightFt());
            oi.setQuantity(qi.getQuantity());
            oi.setEstimatedWeightKg(qi.getEstimatedWeightKg());
            oi.setLineTotal(qi.getLineTotal());
            oi.setSpecSnapshotJson(qi.getRateSnapshotJson() != null ? qi.getRateSnapshotJson() : Map.of());
            orderItemRepository.save(oi);
        }

        createStarterWorkOrder(savedOrder);

        customerRepository.findByIdAndDeletedAtIsNull(savedOrder.getCustomerId()).ifPresent(c ->
                notificationService.notifyUser(
                        c.getUserId(),
                        "ORDER",
                        "Order Confirmed: " + savedOrder.getOrderNumber(),
                        "Fabrication work order initiated. Total INR " + savedOrder.getTotalAmount(),
                        "ORDER",
                        savedOrder.getId(),
                        "/customer/orders"
                )
        );
        notificationService.notifyRoleStaff(
                List.of("OWNER", "ADMIN", "MANAGER", "PRODUCTION_SUPERVISOR"),
                "ORDER",
                "New Order Confirmed: " + savedOrder.getOrderNumber(),
                "Converted from " + quote.getQuotationNumber(),
                "ORDER",
                savedOrder.getId(),
                "/orders"
        );
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "ORDER_CONFIRMED",
                "ORDER",
                savedOrder.getId(),
                null,
                Map.of("orderNumber", savedOrder.getOrderNumber(), "quotationNumber", quote.getQuotationNumber()),
                "Confirmed order " + savedOrder.getOrderNumber()
        );
        return toResponse(savedOrder);
    }

    @Transactional
    public MaterialAllocationResponse allocateMaterial(
            UUID orderId,
            AllocateMaterialRequest req,
            SecurityUserPrincipal actor
    ) {
        OrderEntity order = findOrderOrThrow(orderId);
        WorkOrderEntity wo = workOrderRepository.findFirstByOrderId(orderId).orElse(null);

        inventoryService.applyStockTransaction(
                req.materialId(),
                new StockAdjustmentRequest(
                        StockTransactionType.RESERVE,
                        req.quantity(),
                        null,
                        "ORDER",
                        order.getId(),
                        req.remarks() != null ? req.remarks() : "Allocated to " + order.getOrderNumber()
                ),
                actor
        );

        MaterialAllocationEntity alloc = new MaterialAllocationEntity();
        alloc.setOrderId(order.getId());
        alloc.setWorkOrderId(wo != null ? wo.getId() : null);
        alloc.setMaterialId(req.materialId());
        alloc.setAllocatedQty(req.quantity());
        alloc.setConsumedQty(BigDecimal.ZERO);
        alloc.setStatus("RESERVED");
        alloc.setAllocatedBy(actor.getUserId());
        MaterialAllocationEntity saved = allocationRepository.save(alloc);

        if ("ORDER_CONFIRMED".equals(order.getStatus())) {
            order.setStatus("MATERIAL_PREPARATION");
            orderRepository.save(order);
            if (wo != null && "ORDER_CONFIRMED".equals(wo.getCurrentStage())) {
                wo.setCurrentStage("MATERIAL_PREPARATION");
                wo.setProgressPercent(25);
                workOrderRepository.save(wo);
            }
        }
        return toAllocationResponse(saved);
    }

    @Transactional
    public OrderResponse updateStatus(UUID orderId, String status, SecurityUserPrincipal actor) {
        OrderEntity order = findOrderOrThrow(orderId);
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!VALID_ORDER_STATUSES.contains(normalized)) {
            throw new BusinessRuleException("Invalid order status: " + normalized);
        }
        order.setStatus(normalized);
        if ("COMPLETED".equals(normalized) || "DELIVERED".equals(normalized)) {
            order.setActualCompletionDate(Instant.now());
        }
        OrderEntity saved = orderRepository.save(order);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "ORDER_STATUS_UPDATED",
                "ORDER",
                saved.getId(),
                null,
                Map.of("status", normalized),
                "Updated order " + saved.getOrderNumber() + " to " + normalized
        );
        return toResponse(saved);
    }

    private void createStarterWorkOrder(OrderEntity order) {
        WorkOrderEntity wo = new WorkOrderEntity();
        wo.setWorkOrderNumber(CodeGenerator.nextCode("WO"));
        wo.setOrderId(order.getId());
        wo.setCurrentStage("ORDER_CONFIRMED");
        wo.setProgressPercent(15);
        wo.setPlannedStartDate(LocalDate.now());
        wo.setPlannedEndDate(order.getExpectedDeliveryDate());
        wo.setWorkInstructions("Execute MS/SS cutting, welding, surface finishing & quality check per accepted quotation specs.");
        WorkOrderEntity savedWo = workOrderRepository.save(wo);

        List<String[]> starterTasks = List.of(
                new String[]{"MATERIAL_PREPARATION", "Stage & Reserve Raw MS/SS Materials", "Check grade, thickness, and cut sizes"},
                new String[]{"CUTTING", "Precision Shearing & Section Cutting", "Cut beams, pipes, plates, and bars to tolerance"},
                new String[]{"WELDING", "MIG / TIG / Arc Structural Welding", "Tack, fit-up, full weld, and seam grinding"},
                new String[]{"FINISHING", "Surface Prep, Primer & Powder Coating", "Anti-rust priming, polishing, and final coat"},
                new String[]{"QUALITY_CHECKING", "Dimensions & Weld QC Inspection", "Verify dimensions, alignment, hardware, and finish"}
        );
        for (int idx = 0; idx < starterTasks.size(); idx++) {
            ProductionTaskEntity task = new ProductionTaskEntity();
            task.setWorkOrderId(savedWo.getId());
            task.setStageName(starterTasks.get(idx)[0]);
            task.setTaskTitle(starterTasks.get(idx)[1]);
            task.setTaskDescription(starterTasks.get(idx)[2]);
            task.setSequenceOrder(idx + 1);
            task.setStatus("PENDING");
            task.setPlannedEndDate(order.getExpectedDeliveryDate());
            taskRepository.save(task);
        }
    }

    private OrderEntity findOrderOrThrow(UUID id) {
        return orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    private void enforceAccess(OrderEntity order, SecurityUserPrincipal principal) {
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT", "STOREKEEPER", "PRODUCTION_SUPERVISOR", "SUPERVISOR")) {
            return;
        }
        CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
        if (!customer.getId().equals(order.getCustomerId())) {
            throw new AccessDeniedException("Cannot access another customer's order");
        }
    }

    private void enforceQuoteOrderAccess(QuotationEntity quote, SecurityUserPrincipal principal) {
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER")) {
            return;
        }
        CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
        if (!customer.getId().equals(quote.getCustomerId())) {
            throw new AccessDeniedException("Cannot convert another customer's quotation");
        }
    }

    private OrderResponse toResponse(OrderEntity o) {
        String quoteNumber = quotationRepository.findById(o.getQuotationId())
                .map(QuotationEntity::getQuotationNumber)
                .orElse("-");
        String customerName = customerRepository.findByIdAndDeletedAtIsNull(o.getCustomerId())
                .map(CustomerEntity::getFullName)
                .orElse("Customer");
        WorkOrderEntity wo = workOrderRepository.findFirstByOrderId(o.getId()).orElse(null);
        List<OrderItemResponse> items = orderItemRepository.findByOrderIdOrderByCreatedAtAsc(o.getId()).stream()
                .map(i -> new OrderItemResponse(
                        i.getId(), i.getQuotationItemId(), i.getProductId(), i.getItemName(),
                        i.getDescription(), i.getWidthFt(), i.getHeightFt(), i.getQuantity(),
                        i.getEstimatedWeightKg(), i.getLineTotal()
                ))
                .toList();
        List<MaterialAllocationResponse> allocations = allocationRepository.findByOrderIdOrderByCreatedAtDesc(o.getId()).stream()
                .map(this::toAllocationResponse)
                .toList();
        return new OrderResponse(
                o.getId(), o.getOrderNumber(), o.getQuotationId(), quoteNumber, o.getCustomerId(), customerName,
                o.getProjectId(), wo != null ? wo.getId() : null, wo != null ? wo.getWorkOrderNumber() : null,
                wo != null ? wo.getCurrentStage() : o.getStatus(), wo != null ? wo.getProgressPercent() : 0,
                o.getStatus(), o.getOrderDate(), o.getExpectedDeliveryDate(), o.getSubtotalAmount(),
                o.getDiscountAmount(), o.getGstAmount(), o.getTotalAmount(), o.getCustomerNotes(),
                o.getCreatedAt(), items, allocations
        );
    }

    private MaterialAllocationResponse toAllocationResponse(MaterialAllocationEntity a) {
        MaterialEntity mat = materialRepository.findById(a.getMaterialId()).orElse(null);
        return new MaterialAllocationResponse(
                a.getId(),
                a.getMaterialId(),
                mat != null ? mat.getMaterialCode() : null,
                mat != null ? mat.getName() : null,
                a.getAllocatedQty(),
                a.getConsumedQty(),
                a.getStatus()
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
