package com.sreeselvanindustries.quotations;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.quotations.QuotationDtos.ApprovalDecisionRequest;
import com.sreeselvanindustries.quotations.QuotationDtos.CreateQuotationRequest;
import com.sreeselvanindustries.quotations.QuotationDtos.CustomerQuotationDecisionRequest;
import com.sreeselvanindustries.quotations.QuotationDtos.QuotationResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/quotations")
@Tag(name = "Quotations", description = "Quotation drafting, dual KG/Sq.ft. pricing snapshots, manager approval, and customer response")
public class QuotationController {

    private final QuotationService quotationService;

    public QuotationController(QuotationService quotationService) {
        this.quotationService = quotationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "List quotations (all for management, own for customer)")
    public ResponseEntity<ApiResponse<List<QuotationResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Quotations retrieved",
                quotationService.listQuotations(SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "Get quotation details and approval history")
    public ResponseEntity<ApiResponse<QuotationResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Quotation retrieved",
                quotationService.getQuotation(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Create a quotation with deterministic dual KG/Sq.ft. pricing calculation")
    public ResponseEntity<ApiResponse<QuotationResponse>> create(@Valid @RequestBody CreateQuotationRequest request) {
        QuotationResponse created = quotationService.createQuotation(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Quotation created", created));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Submit a draft quotation for manager approval")
    public ResponseEntity<ApiResponse<QuotationResponse>> submit(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Quotation submitted",
                quotationService.submitForApproval(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Operation(summary = "Approve a quotation and issue to customer")
    public ResponseEntity<ApiResponse<QuotationResponse>> approve(
            @PathVariable UUID id,
            @RequestBody(required = false) ApprovalDecisionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Quotation approved",
                quotationService.approve(id, request, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Operation(summary = "Request revision or reject a quotation internally")
    public ResponseEntity<ApiResponse<QuotationResponse>> reject(
            @PathVariable UUID id,
            @RequestBody(required = false) ApprovalDecisionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Quotation returned",
                quotationService.reject(id, request, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/{id}/customer-response")
    @PreAuthorize("hasAnyRole('CUSTOMER','OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Accept or request changes on an approved quotation")
    public ResponseEntity<ApiResponse<QuotationResponse>> customerRespond(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerQuotationDecisionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Customer quotation decision recorded",
                quotationService.respondAsCustomer(id, request, SecurityUtils.requirePrincipal())
        ));
    }
}
