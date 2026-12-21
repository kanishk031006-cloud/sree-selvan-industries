package com.sreeselvanindustries.payments;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record RecordPaymentRequest(
            @NotNull UUID invoiceId,
            @NotBlank String paymentType,
            @NotBlank String paymentMethod,
            @NotNull @DecimalMin("1.00") BigDecimal amount,
            String notes,
            boolean confirmImmediately
    ) {
    }

    public record PaymentResponse(
            UUID id,
            String paymentReference,
            UUID invoiceId,
            String invoiceNumber,
            UUID orderId,
            UUID customerId,
            String customerName,
            String paymentType,
            String paymentMethod,
            BigDecimal amount,
            String currency,
            String status,
            Instant paidAt,
            String receiptNumber,
            String notes,
            Instant createdAt
    ) {
    }
}
