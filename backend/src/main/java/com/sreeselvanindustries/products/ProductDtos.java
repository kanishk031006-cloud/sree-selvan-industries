package com.sreeselvanindustries.products;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductCategoryResponse(
            UUID id,
            UUID parentId,
            String name,
            String slug,
            String description,
            String imageUrl,
            int displayOrder,
            boolean active
    ) {
    }

    public record CreateCategoryRequest(
            UUID parentId,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 120) String slug,
            String description,
            String imageUrl,
            int displayOrder
    ) {
    }

    public record ProductImageResponse(
            UUID id,
            String imageUrl,
            String altText,
            boolean isPrimary,
            int displayOrder
    ) {
    }

    public record ProductSpecResponse(
            UUID id,
            String specKey,
            String specValue,
            String unit,
            int displayOrder
    ) {
    }

    public record FabricationTemplateResponse(
            UUID id,
            UUID productId,
            String templateCode,
            String templateName,
            String designStyle,
            String defaultMaterialType,
            String defaultFinishType,
            BigDecimal defaultLabourHours,
            BigDecimal wastagePercent,
            Map<String, Object> formulaMetadata,
            boolean active
    ) {
    }

    public record ProductSummaryResponse(
            UUID id,
            UUID categoryId,
            String categoryName,
            String sku,
            String name,
            String slug,
            String shortDescription,
            PricingMethod pricingMethod,
            boolean customizable,
            BigDecimal defaultWidthFt,
            BigDecimal defaultHeightFt,
            BigDecimal estimatedWeightKg,
            String hsnSacCode,
            BigDecimal gstRatePercent,
            boolean featured,
            boolean active,
            String primaryImageUrl,
            Instant createdAt,
            String materialType,
            String sizeSpec,
            BigDecimal thicknessMm,
            String priceUnit,
            BigDecimal purchasePrice,
            BigDecimal sellingPrice,
            BigDecimal pricePerKg,
            BigDecimal pricePerSqft,
            String catalogGroup,
            BigDecimal stockQuantity
    ) {
    }

    public record ProductDetailResponse(
            ProductSummaryResponse product,
            String description,
            List<ProductImageResponse> images,
            List<ProductSpecResponse> specifications,
            List<FabricationTemplateResponse> templates
    ) {
    }

    public record CreateProductRequest(
            @NotNull UUID categoryId,
            @NotBlank @Size(max = 60) String sku,
            @NotBlank @Size(max = 180) String name,
            @Size(max = 180) String slug,
            @Size(max = 400) String shortDescription,
            String description,
            @NotNull PricingMethod pricingMethod,
            boolean customizable,
            BigDecimal defaultWidthFt,
            BigDecimal defaultHeightFt,
            BigDecimal estimatedWeightKg,
            @Size(max = 20) String hsnSacCode,
            @DecimalMin("0.00") BigDecimal gstRatePercent,
            boolean featured,
            @Size(max = 60) String materialType,
            @Size(max = 120) String sizeSpec,
            BigDecimal thicknessMm,
            @Size(max = 40) String priceUnit,
            @DecimalMin("0.00") BigDecimal purchasePrice,
            @DecimalMin("0.00") BigDecimal sellingPrice,
            @DecimalMin("0.00") BigDecimal pricePerKg,
            @DecimalMin("0.00") BigDecimal pricePerSqft,
            @Size(max = 30) String catalogGroup,
            @DecimalMin("0.0000") BigDecimal stockQuantity
    ) {
    }

    public record UpdateProductRequest(
            @Size(max = 180) String name,
            @Size(max = 400) String shortDescription,
            PricingMethod pricingMethod,
            @Size(max = 60) String materialType,
            @Size(max = 120) String sizeSpec,
            BigDecimal thicknessMm,
            @Size(max = 40) String priceUnit,
            @DecimalMin("0.00") BigDecimal purchasePrice,
            @DecimalMin("0.00") BigDecimal sellingPrice,
            @DecimalMin("0.00") BigDecimal pricePerKg,
            @DecimalMin("0.00") BigDecimal pricePerSqft,
            @DecimalMin("0.0000") BigDecimal stockQuantity,
            @DecimalMin("0.00") BigDecimal gstRatePercent,
            Boolean active
    ) {
    }

    public record PublicRawMaterialResponse(
            UUID id,
            String categoryName,
            String materialCode,
            String name,
            String materialFamily,
            String specification,
            String grade,
            BigDecimal thicknessMm,
            String unitOfMeasure,
            BigDecimal weightPerUnitKg,
            BigDecimal sellingRate,
            String sellingUnit,
            BigDecimal availableStock,
            boolean inStock,
            String imageUrl
    ) {
    }

    public record AddProductImageRequest(
            @NotBlank String imageUrl,
            @Size(max = 255) String altText,
            boolean isPrimary,
            int displayOrder
    ) {
    }

    public record AddProductSpecRequest(
            @NotBlank @Size(max = 100) String specKey,
            @NotBlank @Size(max = 255) String specValue,
            @Size(max = 40) String unit,
            int displayOrder
    ) {
    }

    public record CreateTemplateRequest(
            UUID productId,
            @NotBlank @Size(max = 60) String templateCode,
            @NotBlank @Size(max = 180) String templateName,
            @Size(max = 100) String designStyle,
            @Size(max = 100) String defaultMaterialType,
            @Size(max = 100) String defaultFinishType,
            @DecimalMin("0.00") BigDecimal defaultLabourHours,
            @DecimalMin("0.00") BigDecimal wastagePercent,
            Map<String, Object> formulaMetadata
    ) {
    }
}
