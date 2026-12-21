package com.sreeselvanindustries.invoices;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class InvoiceDtos {

    private InvoiceDtos() {
    }

    public record CreateInvoiceFromOrderRequest(
            boolean interStateIgst,
            LocalDate dueDate,
            String paymentTerms,
            BigDecimal adjustmentAmount
    ) {
    }

    public record InvoiceItemResponse(
            UUID id,
            String itemName,
            String description,
            String hsnSacCode,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal gstPercent,
            BigDecimal taxAmount,
            BigDecimal lineTotal
    ) {
    }

    public record InvoiceResponse(
            UUID id,
            String invoiceNumber,
            UUID orderId,
            String orderNumber,
            UUID customerId,
            String customerName,
            String customerAddress,
            String customerGst,
            LocalDate invoiceDate,
            LocalDate dueDate,
            String status,
            BigDecimal subtotalAmount,
            BigDecimal discountAmount,
            BigDecimal adjustmentAmount,
            BigDecimal gstRatePercent,
            BigDecimal cgstAmount,
            BigDecimal sgstAmount,
            BigDecimal igstAmount,
            BigDecimal totalGstAmount,
            BigDecimal totalAmount,
            BigDecimal totalPaid,
            BigDecimal outstandingBalance,
            String paymentTerms,
            Instant createdAt,
            List<InvoiceItemResponse> items
    ) {
    }
}
