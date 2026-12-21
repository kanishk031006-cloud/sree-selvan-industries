package com.sreeselvanindustries.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record CreateOrderFromQuotationRequest(
            LocalDate expectedDeliveryDate,
            String customerNotes
    ) {
    }

    public record AllocateMaterialRequest(
            @NotNull UUID materialId,
            @NotNull @DecimalMin("0.01") BigDecimal quantity,
            String remarks
    ) {
    }

    public record UpdateOrderStatusRequest(
            @NotBlank String status
    ) {
    }

    public record CartCheckoutItemRequest(
            UUID productId,
            UUID materialId,
            @NotBlank String pricingUnit,
            BigDecimal weightKg,
            BigDecimal widthFt,
            BigDecimal heightFt,
            BigDecimal areaSqft,
            BigDecimal quantity,
            String finishSpec,
            String skuOrCode,
            BigDecimal steps
    ) {
        public CartCheckoutItemRequest(
                UUID productId,
                UUID materialId,
                String pricingUnit,
                BigDecimal weightKg,
                BigDecimal widthFt,
                BigDecimal heightFt,
                BigDecimal areaSqft,
                BigDecimal quantity,
                String finishSpec
        ) {
            this(productId, materialId, pricingUnit, weightKg, widthFt, heightFt, areaSqft, quantity, finishSpec, null, null);
        }

        public CartCheckoutItemRequest(
                UUID productId,
                UUID materialId,
                String pricingUnit,
                BigDecimal weightKg,
                BigDecimal widthFt,
                BigDecimal heightFt,
                BigDecimal areaSqft,
                BigDecimal quantity,
                String finishSpec,
                String skuOrCode
        ) {
            this(productId, materialId, pricingUnit, weightKg, widthFt, heightFt, areaSqft, quantity, finishSpec, skuOrCode, null);
        }
    }

    public record CartCheckoutRequest(
            UUID customerId,
            @NotEmpty List<@Valid CartCheckoutItemRequest> items,
            @NotBlank String paymentMethod,
            String paymentType,
            BigDecimal paymentAmount,
            boolean interStateIgst,
            String customerNotes
    ) {
    }

    public record CartCheckoutResponse(
            UUID quotationId,
            String quotationNumber,
            UUID orderId,
            String orderNumber,
            UUID invoiceId,
            String invoiceNumber,
            UUID paymentId,
            String paymentReference,
            String receiptNumber,
            String paymentStatus,
            UUID deliveryId,
            String deliveryNumber,
            BigDecimal subtotalAmount,
            BigDecimal gstAmount,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            BigDecimal outstandingBalance,
            List<OrderItemResponse> items
    ) {
    }

    public record OrderItemResponse(
            UUID id,
            UUID quotationItemId,
            UUID productId,
            String itemName,
            String description,
            BigDecimal widthFt,
            BigDecimal heightFt,
            BigDecimal quantity,
            BigDecimal estimatedWeightKg,
            BigDecimal lineTotal
    ) {
    }

    public record MaterialAllocationResponse(
            UUID id,
            UUID materialId,
            String materialCode,
            String materialName,
            BigDecimal allocatedQty,
            BigDecimal consumedQty,
            String status
    ) {
    }

    public record OrderResponse(
            UUID id,
            String orderNumber,
            UUID quotationId,
            String quotationNumber,
            UUID customerId,
            String customerName,
            UUID projectId,
            UUID workOrderId,
            String workOrderNumber,
            String workOrderStage,
            int progressPercent,
            String status,
            Instant orderDate,
            LocalDate expectedDeliveryDate,
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal gstAmount,
            BigDecimal totalAmount,
            String customerNotes,
            Instant createdAt,
            List<OrderItemResponse> items,
            List<MaterialAllocationResponse> allocations
    ) {
    }
}
