package com.sreeselvanindustries.invoices;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.invoices.InvoiceDtos.CreateInvoiceFromOrderRequest;
import com.sreeselvanindustries.invoices.InvoiceDtos.InvoiceResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices")
@Tag(name = "Invoices & GST Billing", description = "Tax invoice generation with CGST/SGST/IGST breakdown and receivables tracking")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "List invoices")
    public ResponseEntity<ApiResponse<List<InvoiceResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Invoices retrieved",
                invoiceService.listInvoices(SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "Get invoice details")
    public ResponseEntity<ApiResponse<InvoiceResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Invoice retrieved",
                invoiceService.getInvoice(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/from-order/{orderId}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT')")
    @Operation(summary = "Generate a GST tax invoice from a confirmed order")
    public ResponseEntity<ApiResponse<InvoiceResponse>> generateFromOrder(
            @PathVariable UUID orderId,
            @RequestBody(required = false) CreateInvoiceFromOrderRequest request
    ) {
        InvoiceResponse created = invoiceService.generateFromOrder(orderId, request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("GST tax invoice generated", created));
    }
}
