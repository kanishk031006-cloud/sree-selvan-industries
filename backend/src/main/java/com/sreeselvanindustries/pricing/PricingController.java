package com.sreeselvanindustries.pricing;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.pricing.PricingDtos.CreateFinishingRateRequest;
import com.sreeselvanindustries.pricing.PricingDtos.CreateLabourRateRequest;
import com.sreeselvanindustries.pricing.PricingDtos.CreatePricingRuleRequest;
import com.sreeselvanindustries.pricing.PricingDtos.CreateTransportRateRequest;
import com.sreeselvanindustries.pricing.PricingDtos.FinishingRateResponse;
import com.sreeselvanindustries.pricing.PricingDtos.LabourRateResponse;
import com.sreeselvanindustries.pricing.PricingDtos.PricingOverviewResponse;
import com.sreeselvanindustries.pricing.PricingDtos.PricingRuleResponse;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationRequest;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationResponse;
import com.sreeselvanindustries.pricing.PricingDtos.TransportRateResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pricing")
@Tag(name = "Pricing Engine", description = "Deterministic area/KG/BOM/finishing/transport rate configuration and quote calculation")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT')")
    @Operation(summary = "List active pricing rules, labour rates, finishing rates, and transport rates")
    public ResponseEntity<ApiResponse<PricingOverviewResponse>> overview() {
        return ResponseEntity.ok(ApiResponse.ok("Pricing overview retrieved", pricingService.getOverview()));
    }

    @PostMapping("/rules")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    @Operation(summary = "Create a new pricing rule")
    public ResponseEntity<ApiResponse<PricingRuleResponse>> createRule(
            @Valid @RequestBody CreatePricingRuleRequest request
    ) {
        PricingRuleResponse created = pricingService.createRule(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Pricing rule created", created));
    }

    @PostMapping("/labour-rates")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Create a new labour / fabrication operation tariff")
    public ResponseEntity<ApiResponse<LabourRateResponse>> createLabourRate(
            @Valid @RequestBody CreateLabourRateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Labour rate created", pricingService.createLabourRate(request, SecurityUtils.requirePrincipal())));
    }

    @PostMapping("/finishing-rates")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Create a new surface finishing tariff")
    public ResponseEntity<ApiResponse<FinishingRateResponse>> createFinishingRate(
            @Valid @RequestBody CreateFinishingRateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Finishing rate created", pricingService.createFinishingRate(request, SecurityUtils.requirePrincipal())));
    }

    @PostMapping("/transport-rates")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Create a new transport vehicle weight-distance tariff")
    public ResponseEntity<ApiResponse<TransportRateResponse>> createTransportRate(
            @Valid @RequestBody CreateTransportRateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Transport rate created", pricingService.createTransportRate(request, SecurityUtils.requirePrincipal())));
    }

    @PostMapping("/calculate")
    @Operation(summary = "Calculate deterministic fabrication estimate supporting both Sq.ft./area and KG/weight modes")
    public ResponseEntity<ApiResponse<QuoteCalculationResponse>> calculate(
            @Valid @RequestBody QuoteCalculationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Deterministic quote calculated",
                pricingService.calculateDeterministicQuote(request)
        ));
    }
}
