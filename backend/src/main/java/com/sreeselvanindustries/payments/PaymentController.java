package com.sreeselvanindustries.payments;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.payments.PaymentDtos.PaymentResponse;
import com.sreeselvanindustries.payments.PaymentDtos.RecordPaymentRequest;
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
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments & Reconciliation", description = "Online UPI/Razorpay, cash receipts, partial/advance payments, and ledger reconciliation")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "List payments")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Payments retrieved",
                paymentService.listPayments(SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "Record a payment or checkout transaction against an invoice")
    public ResponseEntity<ApiResponse<PaymentResponse>> record(@Valid @RequestBody RecordPaymentRequest request) {
        PaymentResponse created = paymentService.recordPayment(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment recorded", created));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','ACCOUNTANT')")
    @Operation(summary = "Verify and reconcile a pending payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> confirm(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Payment confirmed",
                paymentService.confirmPayment(id, SecurityUtils.requirePrincipal())
        ));
    }
}
