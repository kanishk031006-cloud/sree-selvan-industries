package com.sreeselvanindustries.quotations;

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

public final class QuotationDtos {

    private QuotationDtos() {
    }

    public record CreateQuotationItemRequest(
            UUID productId,
            @NotBlank String itemName,
            String description,
            String pricingMethod,
            @DecimalMin("0.1") BigDecimal widthFt,
            @DecimalMin("0.1") BigDecimal heightFt,
            @NotNull @DecimalMin("0.01") BigDecimal quantity,
            @DecimalMin("0") BigDecimal estimatedWeightKg,
            String materialPreference,
            String finishSpec,
            boolean installationRequired,
            @DecimalMin("0.00") BigDecimal customUnitRate
    ) {
    }

    public record CreateQuotationRequest(
            UUID enquiryId,
            UUID customerId,
            UUID projectId,
            @NotEmpty List<@Valid CreateQuotationItemRequest> items,
            @DecimalMin("0") BigDecimal distanceKm,
            @DecimalMin("0.00") BigDecimal discountAmount,
            @DecimalMin("0.00") BigDecimal gstRatePercent,
            String customerNotes,
            String internalNotes,
            String termsAndConditions,
            boolean submitForApproval
    ) {
    }

    public record ApprovalDecisionRequest(
            String comments,
            boolean rejectPermanently,
            @DecimalMin("0.00") BigDecimal overrideDiscountAmount
    ) {
    }

    public record CustomerQuotationDecisionRequest(
            @NotBlank String decision,
            String feedback
    ) {
    }

    public record QuotationItemResponse(
            UUID id,
            UUID productId,
            String itemName,
            String description,
            String pricingMethod,
            BigDecimal widthFt,
            BigDecimal heightFt,
            BigDecimal areaSqftPerUnit,
            BigDecimal quantity,
            BigDecimal totalAreaSqft,
            BigDecimal estimatedWeightKg,
            String materialPreference,
            String finishSpec,
            boolean installationReq,
            BigDecimal unitRate,
            BigDecimal materialCost,
            BigDecimal finishingCost,
            BigDecimal lineTotal
    ) {
    }

    public record QuotationApprovalResponse(
            UUID id,
            int versionNumber,
            String decision,
            UUID reviewedBy,
            String comments,
            Instant decidedAt
    ) {
    }

    public record QuotationResponse(
            UUID id,
            String quotationNumber,
            UUID enquiryId,
            UUID customerId,
            String customerName,
            UUID projectId,
            int versionNumber,
            String status,
            String pricingSummaryMode,
            BigDecimal materialCost,
            BigDecimal labourCost,
            BigDecimal finishingCost,
            BigDecimal installationCost,
            BigDecimal wastageCost,
            BigDecimal transportCost,
            BigDecimal estimatedTotalWeightKg,
            BigDecimal estimatedDistanceKm,
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal taxableAmount,
            BigDecimal gstRatePercent,
            BigDecimal gstAmount,
            BigDecimal totalAmount,
            LocalDate validUntil,
            String termsAndConditions,
            String customerNotes,
            String internalNotes,
            String customerFeedback,
            Instant approvedAt,
            Instant customerRespondedAt,
            Instant createdAt,
            List<QuotationItemResponse> items,
            List<QuotationApprovalResponse> approvals
    ) {
    }
}
