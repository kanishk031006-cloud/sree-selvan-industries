package com.sreeselvanindustries.purchases;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.inventory.InventoryService;
import com.sreeselvanindustries.inventory.MaterialEntity;
import com.sreeselvanindustries.inventory.MaterialRepository;
import com.sreeselvanindustries.purchases.PurchaseDtos.CreateGoodsReceiptRequest;
import com.sreeselvanindustries.purchases.PurchaseDtos.CreatePurchaseOrderRequest;
import com.sreeselvanindustries.purchases.PurchaseDtos.CreateSupplierPaymentRequest;
import com.sreeselvanindustries.purchases.PurchaseDtos.GoodsReceiptResponse;
import com.sreeselvanindustries.purchases.PurchaseDtos.PurchaseOrderItemRequest;
import com.sreeselvanindustries.purchases.PurchaseDtos.PurchaseOrderItemResponse;
import com.sreeselvanindustries.purchases.PurchaseDtos.PurchaseOrderResponse;
import com.sreeselvanindustries.purchases.PurchaseDtos.ReceiptItemInput;
import com.sreeselvanindustries.purchases.PurchaseDtos.SupplierPaymentResponse;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.suppliers.SupplierEntity;
import com.sreeselvanindustries.suppliers.SupplierRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseService {

    private final PurchaseOrderRepository poRepository;
    private final PurchaseOrderItemRepository poItemRepository;
    private final GoodsReceiptRepository goodsReceiptRepository;
    private final SupplierPaymentRepository supplierPaymentRepository;
    private final SupplierRepository supplierRepository;
    private final MaterialRepository materialRepository;
    private final InventoryService inventoryService;
    private final AuditService auditService;

    public PurchaseService(
            PurchaseOrderRepository poRepository,
            PurchaseOrderItemRepository poItemRepository,
            GoodsReceiptRepository goodsReceiptRepository,
            SupplierPaymentRepository supplierPaymentRepository,
            SupplierRepository supplierRepository,
            MaterialRepository materialRepository,
            InventoryService inventoryService,
            AuditService auditService
    ) {
        this.poRepository = poRepository;
        this.poItemRepository = poItemRepository;
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.supplierPaymentRepository = supplierPaymentRepository;
        this.supplierRepository = supplierRepository;
        this.materialRepository = materialRepository;
        this.inventoryService = inventoryService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderResponse> listPurchaseOrders(
            UUID supplierId,
            PurchaseOrderStatus status,
            int page,
            int size
    ) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<PurchaseOrderEntity> result;
        if (supplierId != null) {
            result = poRepository.findBySupplierIdOrderByCreatedAtDesc(supplierId, pageable);
        } else if (status != null) {
            result = poRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        } else {
            result = poRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrder(UUID id) {
        PurchaseOrderEntity po = poRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found"));
        return toResponse(po);
    }

    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(CreatePurchaseOrderRequest req, SecurityUserPrincipal actor) {
        SupplierEntity supplier = supplierRepository.findByIdAndDeletedAtIsNull(req.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        PurchaseOrderEntity po = new PurchaseOrderEntity();
        po.setPoNumber(CodeGenerator.nextCode("PO"));
        po.setSupplierId(supplier.getId());
        po.setOrderDate(req.orderDate() != null ? req.orderDate() : LocalDate.now());
        po.setExpectedDate(req.expectedDate());
        po.setStatus(PurchaseOrderStatus.SENT);
        po.setNotes(req.notes());
        po.setCreatedBy(actor.getUserId());

        PurchaseOrderEntity savedPo = poRepository.save(po);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;

        for (PurchaseOrderItemRequest itemReq : req.items()) {
            MaterialEntity mat = materialRepository.findByIdAndDeletedAtIsNull(itemReq.materialId())
                    .orElseThrow(() -> new ResourceNotFoundException("Material not found: " + itemReq.materialId()));
            BigDecimal gstPct = itemReq.gstPercent() != null ? itemReq.gstPercent() : new BigDecimal("18.00");
            BigDecimal lineNet = itemReq.orderedQty().multiply(itemReq.unitRate()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTax = lineNet.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = lineNet.add(lineTax);

            PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
            item.setPurchaseOrderId(savedPo.getId());
            item.setMaterialId(mat.getId());
            item.setOrderedQty(itemReq.orderedQty());
            item.setUnitRate(itemReq.unitRate());
            item.setGstPercent(gstPct);
            item.setLineTotal(lineTotal);
            poItemRepository.save(item);

            subtotal = subtotal.add(lineNet);
            totalTax = totalTax.add(lineTax);
        }

        savedPo.setSubtotalAmount(subtotal);
        savedPo.setTaxAmount(totalTax);
        savedPo.setTotalAmount(subtotal.add(totalTax));
        savedPo = poRepository.save(savedPo);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "PURCHASE_ORDER_CREATED",
                "PURCHASE_ORDER",
                savedPo.getId(),
                null,
                Map.of("poNumber", savedPo.getPoNumber(), "totalAmount", savedPo.getTotalAmount()),
                "Created purchase order " + savedPo.getPoNumber()
        );
        return toResponse(savedPo);
    }

    @Transactional
    public GoodsReceiptResponse recordGoodsReceipt(
            UUID poId,
            CreateGoodsReceiptRequest req,
            SecurityUserPrincipal actor
    ) {
        PurchaseOrderEntity po = poRepository.findById(poId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found"));
        if (po.getStatus() == PurchaseOrderStatus.CANCELLED || po.getStatus() == PurchaseOrderStatus.RECEIVED) {
            throw new BusinessRuleException("Cannot record goods receipt for PO in status " + po.getStatus());
        }

        SupplierEntity supplier = supplierRepository.findByIdAndDeletedAtIsNull(po.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        List<PurchaseOrderItemEntity> poItems = poItemRepository.findByPurchaseOrderIdOrderByCreatedAtAsc(po.getId());
        List<Map<String, Object>> receiptSummary = new ArrayList<>();
        BigDecimal receivedValueWithTax = BigDecimal.ZERO;

        for (ReceiptItemInput input : req.items()) {
            PurchaseOrderItemEntity item = poItems.stream()
                    .filter(i -> i.getId().equals(input.purchaseOrderItemId()))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("PO item not found: " + input.purchaseOrderItemId()));

            BigDecimal remaining = item.getOrderedQty().subtract(item.getReceivedQty());
            if (input.receivedQty().compareTo(remaining) > 0) {
                throw new BusinessRuleException("Received quantity exceeds remaining ordered quantity for item " + item.getId());
            }

            item.setReceivedQty(item.getReceivedQty().add(input.receivedQty()));
            poItemRepository.save(item);

            inventoryService.recordReceipt(
                    item.getMaterialId(),
                    input.receivedQty(),
                    item.getUnitRate(),
                    "PURCHASE_ORDER",
                    po.getId(),
                    "Goods receipt for " + po.getPoNumber(),
                    actor.getUserId()
            );

            BigDecimal lineNet = input.receivedQty().multiply(item.getUnitRate()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTax = lineNet.multiply(item.getGstPercent()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            receivedValueWithTax = receivedValueWithTax.add(lineNet).add(lineTax);

            receiptSummary.add(Map.of(
                    "purchaseOrderItemId", item.getId().toString(),
                    "materialId", item.getMaterialId().toString(),
                    "receivedQty", input.receivedQty(),
                    "unitRate", item.getUnitRate()
            ));
        }

        boolean allReceived = poItems.stream().allMatch(i -> i.getReceivedQty().compareTo(i.getOrderedQty()) >= 0);
        po.setStatus(allReceived ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED);
        poRepository.save(po);

        supplier.setOutstandingBalance(supplier.getOutstandingBalance().add(receivedValueWithTax));
        supplierRepository.save(supplier);

        GoodsReceiptEntity grn = new GoodsReceiptEntity();
        grn.setReceiptNumber(CodeGenerator.nextCode("GRN"));
        grn.setPurchaseOrderId(po.getId());
        grn.setSupplierInvoiceNo(req.supplierInvoiceNo());
        grn.setReceivedDate(Instant.now());
        grn.setReceivedBy(actor.getUserId());
        grn.setRemarks(req.remarks());
        grn.setReceiptItemsJson(receiptSummary);
        GoodsReceiptEntity savedGrn = goodsReceiptRepository.save(grn);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "GOODS_RECEIPT_RECORDED",
                "GOODS_RECEIPT",
                savedGrn.getId(),
                null,
                Map.of("receiptNumber", savedGrn.getReceiptNumber(), "poNumber", po.getPoNumber()),
                "Recorded goods receipt " + savedGrn.getReceiptNumber() + " for " + po.getPoNumber()
        );

        return new GoodsReceiptResponse(
                savedGrn.getId(),
                savedGrn.getReceiptNumber(),
                savedGrn.getPurchaseOrderId(),
                savedGrn.getSupplierInvoiceNo(),
                savedGrn.getReceivedDate(),
                savedGrn.getRemarks(),
                savedGrn.getReceiptItemsJson()
        );
    }

    @Transactional
    public SupplierPaymentResponse recordSupplierPayment(
            CreateSupplierPaymentRequest req,
            SecurityUserPrincipal actor
    ) {
        SupplierEntity supplier = supplierRepository.findByIdAndDeletedAtIsNull(req.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        if (req.purchaseOrderId() != null) {
            PurchaseOrderEntity po = poRepository.findById(req.purchaseOrderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found"));
            if (!po.getSupplierId().equals(supplier.getId())) {
                throw new BusinessRuleException("Purchase order does not belong to the specified supplier");
            }
            po.setPaidAmount(po.getPaidAmount().add(req.amount()));
            poRepository.save(po);
        }

        BigDecimal newBalance = supplier.getOutstandingBalance().subtract(req.amount());
        supplier.setOutstandingBalance(newBalance.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : newBalance);
        supplierRepository.save(supplier);

        SupplierPaymentEntity payment = new SupplierPaymentEntity();
        payment.setPaymentReference(CodeGenerator.nextCode("SPAY"));
        payment.setSupplierId(supplier.getId());
        payment.setPurchaseOrderId(req.purchaseOrderId());
        payment.setAmount(req.amount());
        payment.setPaymentMethod(req.paymentMethod());
        payment.setPaymentDate(Instant.now());
        payment.setTransactionRef(req.transactionRef());
        payment.setRecordedBy(actor.getUserId());
        payment.setNotes(req.notes());
        SupplierPaymentEntity saved = supplierPaymentRepository.save(payment);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "SUPPLIER_PAYMENT_RECORDED",
                "SUPPLIER_PAYMENT",
                saved.getId(),
                null,
                Map.of("paymentReference", saved.getPaymentReference(), "amount", saved.getAmount()),
                "Recorded supplier payment " + saved.getPaymentReference()
        );

        return new SupplierPaymentResponse(
                saved.getId(),
                saved.getPaymentReference(),
                saved.getSupplierId(),
                saved.getPurchaseOrderId(),
                saved.getAmount(),
                saved.getPaymentMethod(),
                saved.getPaymentDate(),
                saved.getTransactionRef(),
                saved.getNotes()
        );
    }

    private PurchaseOrderResponse toResponse(PurchaseOrderEntity po) {
        String supplierName = supplierRepository.findByIdAndDeletedAtIsNull(po.getSupplierId())
                .map(SupplierEntity::getCompanyName)
                .orElse("Supplier");
        List<PurchaseOrderItemResponse> items = poItemRepository
                .findByPurchaseOrderIdOrderByCreatedAtAsc(po.getId()).stream()
                .map(i -> {
                    MaterialEntity mat = materialRepository.findById(i.getMaterialId()).orElse(null);
                    return new PurchaseOrderItemResponse(
                            i.getId(),
                            i.getMaterialId(),
                            mat != null ? mat.getMaterialCode() : null,
                            mat != null ? mat.getName() : null,
                            i.getOrderedQty(),
                            i.getReceivedQty(),
                            i.getUnitRate(),
                            i.getGstPercent(),
                            i.getLineTotal()
                    );
                })
                .toList();

        return new PurchaseOrderResponse(
                po.getId(),
                po.getPoNumber(),
                po.getSupplierId(),
                supplierName,
                po.getOrderDate(),
                po.getExpectedDate(),
                po.getStatus(),
                po.getSubtotalAmount(),
                po.getTaxAmount(),
                po.getTotalAmount(),
                po.getPaidAmount(),
                po.getNotes(),
                items,
                po.getCreatedAt()
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
