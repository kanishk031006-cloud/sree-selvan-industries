package com.sreeselvanindustries.aiquotation;

import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AgentStatusResponse;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AiEnquirySummaryResponse;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AiEnquiryThreadResponse;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.FollowUpMessageRequest;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.StartAiEnquiryRequest;
import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai-quotations")
@Tag(name = "AI Quotation & Enquiries", description = "Conversational specification extraction and deterministic estimate generation")
public class AiQuotationController {

    private final AiQuotationService aiQuotationService;

    public AiQuotationController(AiQuotationService aiQuotationService) {
        this.aiQuotationService = aiQuotationService;
    }

    @GetMapping("/agent-status")
    @Operation(summary = "Check active AI quotation agent provider, model, and available pricing tools")
    public ResponseEntity<ApiResponse<AgentStatusResponse>> agentStatus() {
        return ResponseEntity.ok(ApiResponse.ok(
                "AI quotation agent status retrieved",
                aiQuotationService.getAgentStatus()
        ));
    }

    @PostMapping("/enquiries")
    @Operation(summary = "Start a conversational AI quotation enquiry (public or authenticated)")
    public ResponseEntity<ApiResponse<AiEnquiryThreadResponse>> startEnquiry(
            @Valid @RequestBody StartAiEnquiryRequest request
    ) {
        AiEnquiryThreadResponse thread = aiQuotationService.startEnquiry(
                request,
                SecurityUtils.currentPrincipal().orElse(null)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("AI enquiry created", thread));
    }

    @PostMapping("/enquiries/{id}/messages")
    @Operation(summary = "Send a follow-up message to refine fabrication specifications")
    public ResponseEntity<ApiResponse<AiEnquiryThreadResponse>> addMessage(
            @PathVariable UUID id,
            @Valid @RequestBody FollowUpMessageRequest request
    ) {
        AiEnquiryThreadResponse thread = aiQuotationService.addFollowUpMessage(
                id,
                request,
                SecurityUtils.currentPrincipal().orElse(null)
        );
        return ResponseEntity.ok(ApiResponse.ok("Specifications updated", thread));
    }

    @GetMapping("/enquiries")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "List AI quotation enquiries")
    public ResponseEntity<ApiResponse<PageResponse<AiEnquirySummaryResponse>>> listEnquiries(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "AI enquiries retrieved",
                aiQuotationService.listEnquiries(page, size, SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/enquiries/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Get full AI enquiry thread and extracted specifications")
    public ResponseEntity<ApiResponse<AiEnquiryThreadResponse>> getThread(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "AI enquiry retrieved",
                aiQuotationService.getEnquiryThread(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PatchMapping("/enquiries/{id}/validate")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Validate extracted specifications and mark ready for pricing")
    public ResponseEntity<ApiResponse<AiEnquirySummaryResponse>> validate(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "AI enquiry specifications validated",
                aiQuotationService.markValidated(id, SecurityUtils.requirePrincipal())
        ));
    }
}
