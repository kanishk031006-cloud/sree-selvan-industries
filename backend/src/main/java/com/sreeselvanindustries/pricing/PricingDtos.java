package com.sreeselvanindustries.pricing;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class PricingDtos {

    private PricingDtos() {
    }

    public record PricingRuleResponse(
            UUID id,
            String ruleCode,
            String ruleName,
            UUID productCategoryId,
            String pricingMethod,
            BigDecimal areaRatePerSqft,
            BigDecimal wastagePercent,
            BigDecimal gstRatePercent,
            BigDecimal discountCapPercent,
            boolean active
    ) {
    }

    public record CreatePricingRuleRequest(
            @NotBlank @Size(max = 60) String ruleCode,
            @NotBlank @Size(max = 150) String ruleName,
            UUID productCategoryId,
            @NotBlank String pricingMethod,
            @NotNull @DecimalMin("0.00") BigDecimal areaRatePerSqft,
            @DecimalMin("0.00") BigDecimal wastagePercent,
            @DecimalMin("0.00") BigDecimal gstRatePercent,
            @DecimalMin("0.00") BigDecimal discountCapPercent
    ) {
    }

    public record QuoteCalculationRequest(
            UUID productCategoryId,
            @NotNull @DecimalMin("0.1") BigDecimal widthFt,
            @NotNull @DecimalMin("0.1") BigDecimal heightFt,
            @NotNull @DecimalMin("1") BigDecimal quantity,
            String materialPreference,
            String finishType,
            boolean installationRequired,
            @DecimalMin("0") BigDecimal distanceKm,
            UUID productId,
            String calculationMode,
            @DecimalMin("0") BigDecimal estimatedWeightKg
    ) {
        public QuoteCalculationRequest(
                UUID productCategoryId,
                BigDecimal widthFt,
                BigDecimal heightFt,
                BigDecimal quantity,
                String materialPreference,
                String finishType,
                boolean installationRequired,
                BigDecimal distanceKm
        ) {
            this(productCategoryId, widthFt, heightFt, quantity, materialPreference, finishType, installationRequired, distanceKm, null, "BOTH", null);
        }
    }

    public record QuoteCalculationResponse(
            BigDecimal areaSqftPerUnit,
            BigDecimal totalAreaSqft,
            BigDecimal areaRatePerSqft,
            BigDecimal materialAndFabricationCost,
            BigDecimal finishingCost,
            BigDecimal installationCost,
            BigDecimal wastageCost,
            BigDecimal transportCost,
            BigDecimal subtotalAmount,
            BigDecimal gstRatePercent,
            BigDecimal gstAmount,
            BigDecimal totalAmount,
            BigDecimal estimatedWeightKg,
            BigDecimal ratePerKg,
            BigDecimal weightBasedCost,
            BigDecimal areaBasedCost,
            BigDecimal dualComparisonTotalArea,
            BigDecimal dualComparisonTotalWeight,
            String appliedCalculationMode
    ) {
    }

    public record LabourRateResponse(
            UUID id,
            String rateCode,
            String operationType,
            String description,
            String rateUnit,
            BigDecimal rateAmount,
            boolean active
    ) {
    }

    public record CreateLabourRateRequest(
            @NotBlank @Size(max = 60) String rateCode,
            @NotBlank @Size(max = 50) String operationType,
            @NotBlank @Size(max = 200) String description,
            @NotBlank @Size(max = 30) String rateUnit,
            @NotNull @DecimalMin("0.00") BigDecimal rateAmount
    ) {
    }

    public record FinishingRateResponse(
            UUID id,
            String rateCode,
            String finishType,
            String description,
            String rateUnit,
            BigDecimal rateAmount,
            boolean active
    ) {
    }

    public record CreateFinishingRateRequest(
            @NotBlank @Size(max = 60) String rateCode,
            @NotBlank @Size(max = 80) String finishType,
            @Size(max = 200) String description,
            @NotBlank @Size(max = 30) String rateUnit,
            @NotNull @DecimalMin("0.00") BigDecimal rateAmount
    ) {
    }

    public record TransportRateResponse(
            UUID id,
            String rateCode,
            String vehicleType,
            BigDecimal minWeightKg,
            BigDecimal maxWeightKg,
            BigDecimal ratePerKgPerKm,
            BigDecimal minimumCharge,
            BigDecimal loadingCharge,
            BigDecimal unloadingCharge,
            String tripMode,
            boolean active
    ) {
    }

    public record CreateTransportRateRequest(
            @NotBlank @Size(max = 60) String rateCode,
            @NotBlank @Size(max = 60) String vehicleType,
            @NotNull @DecimalMin("0.00") BigDecimal minWeightKg,
            @NotNull @DecimalMin("1.00") BigDecimal maxWeightKg,
            @NotNull @DecimalMin("0.0000") BigDecimal ratePerKgPerKm,
            @NotNull @DecimalMin("0.00") BigDecimal minimumCharge,
            @DecimalMin("0.00") BigDecimal loadingCharge,
            @DecimalMin("0.00") BigDecimal unloadingCharge,
            @Size(max = 20) String tripMode
    ) {
    }

    public record PricingOverviewResponse(
            List<PricingRuleResponse> rules,
            List<LabourRateResponse> labourRates,
            List<FinishingRateResponse> finishingRates,
            List<TransportRateResponse> transportRates
    ) {
        public PricingOverviewResponse(List<PricingRuleResponse> rules) {
            this(rules, List.of(), List.of(), List.of());
        }
    }
}
