package com.sreeselvanindustries.aiquotation;

import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AiQuotationDtos {

    private AiQuotationDtos() {
    }

    public record StartAiEnquiryRequest(
            @Size(max = 150) String fullName,
            @Pattern(regexp = "^[0-9+\\-\\s()]{10,18}$", message = "Enter a valid mobile number") String phone,
            @Size(max = 120) String productCategoryName,
            @Size(max = 120) String materialPreference,
            @Size(max = 150) String finishingPreference,
            Boolean installationRequired,
            @Size(max = 255) String deliveryLocationText,
            @NotBlank(message = "Please describe your fabrication requirement")
            @Size(max = 2500)
            String message
    ) {
    }

    public record FollowUpMessageRequest(
            @NotBlank(message = "Message is required")
            @Size(max = 2500)
            String message
    ) {
    }

    public record AiMessageResponse(
            UUID id,
            EnquirySenderRole senderRole,
            String messageText,
            Map<String, Object> structuredData,
            Instant createdAt
    ) {
    }

    public record AiEnquirySummaryResponse(
            UUID id,
            String enquiryNumber,
            UUID customerId,
            String customerName,
            EnquiryChannel sourceChannel,
            EnquiryStatus status,
            String productCategoryName,
            String materialPreference,
            String finishingPreference,
            Boolean installationRequired,
            String deliveryLocationText,
            boolean specValidated,
            Map<String, Object> extractedSpecs,
            Instant createdAt
    ) {
    }

    public record AgentStatusResponse(
            boolean enabled,
            String provider,
            String model,
            String mode,
            List<String> tools
    ) {
    }

    public record AiEnquiryThreadResponse(
            AiEnquirySummaryResponse enquiry,
            List<AiMessageResponse> messages,
            QuoteCalculationResponse estimatedQuote,
            List<String> missingFields,
            String agentMode,
            String agentModel,
            List<String> toolsUsed,
            Map<String, Object> stepQuote
    ) {
    }
}
