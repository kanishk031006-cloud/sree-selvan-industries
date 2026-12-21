package com.sreeselvanindustries.inventory;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record MaterialCategoryResponse(
            UUID id,
            String code,
            String name,
            String description,
            boolean active
    ) {
    }

    public record CreateMaterialCategoryRequest(
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 120) String name,
            String description
    ) {
    }

    public record MaterialInventoryResponse(
            UUID id,
            UUID categoryId,
            String categoryName,
            String materialCode,
            String name,
            String specification,
            String grade,
            BigDecimal thicknessMm,
            UnitOfMeasure unitOfMeasure,
            BigDecimal weightPerUnitKg,
            BigDecimal minimumStock,
            BigDecimal reorderQuantity,
            BigDecimal lastPurchaseRate,
            BigDecimal availableStock,
            BigDecimal reservedStock,
            BigDecimal consumedStock,
            String warehouseLoc,
            boolean lowStock,
            boolean active,
            Instant createdAt,
            String materialFamily,
            BigDecimal sellingRate,
            String sellingUnit
    ) {
    }

    public record CreateMaterialRequest(
            @NotNull UUID categoryId,
            @NotBlank @Size(max = 60) String materialCode,
            @NotBlank @Size(max = 180) String name,
            @Size(max = 255) String specification,
            @Size(max = 80) String grade,
            BigDecimal thicknessMm,
            @NotNull UnitOfMeasure unitOfMeasure,
            BigDecimal weightPerUnitKg,
            @DecimalMin("0.0000") BigDecimal minimumStock,
            @DecimalMin("0.0000") BigDecimal reorderQuantity,
            @DecimalMin("0.00") BigDecimal lastPurchaseRate,
            @DecimalMin("0.0000") BigDecimal initialStock,
            @Size(max = 100) String warehouseLoc,
            @Size(max = 40) String materialFamily,
            @DecimalMin("0.00") BigDecimal sellingRate,
            @Size(max = 30) String sellingUnit
    ) {
    }

    public record UpdateMaterialRatesRequest(
            @DecimalMin("0.00") BigDecimal lastPurchaseRate,
            @DecimalMin("0.00") BigDecimal sellingRate,
            @Size(max = 30) String sellingUnit,
            @DecimalMin("0.0000") BigDecimal minimumStock
    ) {
    }

    public record StockAdjustmentRequest(
            @NotNull StockTransactionType transactionType,
            @NotNull @DecimalMin(value = "0.0001", message = "Quantity must be greater than zero") BigDecimal quantity,
            @DecimalMin("0.00") BigDecimal unitCost,
            @Size(max = 50) String referenceType,
            UUID referenceId,
            String remarks
    ) {
    }

    public record StockTransactionResponse(
            UUID id,
            UUID materialId,
            String materialCode,
            String materialName,
            StockTransactionType transactionType,
            BigDecimal quantity,
            BigDecimal unitCost,
            BigDecimal availableAfter,
            BigDecimal reservedAfter,
            BigDecimal consumedAfter,
            String referenceType,
            UUID referenceId,
            String remarks,
            UUID createdBy,
            Instant createdAt
    ) {
    }
}
