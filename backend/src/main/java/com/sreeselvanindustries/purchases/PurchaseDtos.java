package com.sreeselvanindustries.purchases;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PurchaseDtos {

    private PurchaseDtos() {
    }

    public record PurchaseOrderItemRequest(
            @NotNull UUID materialId,
            @NotNull @DecimalMin("0.0001") BigDecimal orderedQty,
            @NotNull @DecimalMin("0.00") BigDecimal unitRate,
            @DecimalMin("0.00") BigDecimal gstPercent
    ) {
    }

    public record CreatePurchaseOrderRequest(
            @NotNull UUID supplierId,
            LocalDate orderDate,
            LocalDate expectedDate,
            String notes,
            @NotEmpty @Valid List<PurchaseOrderItemRequest> items
    ) {
    }

    public record PurchaseOrderItemResponse(
            UUID id,
            UUID materialId,
            String materialCode,
            String materialName,
            BigDecimal orderedQty,
            BigDecimal receivedQty,
            BigDecimal unitRate,
            BigDecimal gstPercent,
            BigDecimal lineTotal
    ) {
    }

    public record PurchaseOrderResponse(
            UUID id,
            String poNumber,
            UUID supplierId,
            String supplierName,
            LocalDate orderDate,
            LocalDate expectedDate,
            PurchaseOrderStatus status,
            BigDecimal subtotalAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            String notes,
            List<PurchaseOrderItemResponse> items,
            Instant createdAt
    ) {
    }

    public record ReceiptItemInput(
            @NotNull UUID purchaseOrderItemId,
            @NotNull @DecimalMin("0.0001") BigDecimal receivedQty
    ) {
    }

    public record CreateGoodsReceiptRequest(
            @Size(max = 80) String supplierInvoiceNo,
            String remarks,
            @NotEmpty @Valid List<ReceiptItemInput> items
    ) {
    }

    public record GoodsReceiptResponse(
            UUID id,
            String receiptNumber,
            UUID purchaseOrderId,
            String supplierInvoiceNo,
            Instant receivedDate,
            String remarks,
            List<Map<String, Object>> receiptItems
    ) {
    }

    public record CreateSupplierPaymentRequest(
            @NotNull UUID supplierId,
            UUID purchaseOrderId,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotNull SupplierPaymentMethod paymentMethod,
            @Size(max = 120) String transactionRef,
            String notes
    ) {
    }

    public record SupplierPaymentResponse(
            UUID id,
            String paymentReference,
            UUID supplierId,
            UUID purchaseOrderId,
            BigDecimal amount,
            SupplierPaymentMethod paymentMethod,
            Instant paymentDate,
            String transactionRef,
            String notes
    ) {
    }
}
