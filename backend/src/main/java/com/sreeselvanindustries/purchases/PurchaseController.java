package com.sreeselvanindustries.purchases;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.purchases.PurchaseDtos.CreateGoodsReceiptRequest;
import com.sreeselvanindustries.purchases.PurchaseDtos.CreatePurchaseOrderRequest;
import com.sreeselvanindustries.purchases.PurchaseDtos.CreateSupplierPaymentRequest;
import com.sreeselvanindustries.purchases.PurchaseDtos.GoodsReceiptResponse;
import com.sreeselvanindustries.purchases.PurchaseDtos.PurchaseOrderResponse;
import com.sreeselvanindustries.purchases.PurchaseDtos.SupplierPaymentResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/purchases")
@Tag(name = "Purchases & GRN", description = "Purchase orders, goods receipts (stock-in), and supplier payments")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','STOREKEEPER','ACCOUNTANT','MANAGER')")
    @Operation(summary = "List purchase orders")
    public ResponseEntity<ApiResponse<PageResponse<PurchaseOrderResponse>>> listPurchaseOrders(
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Purchase orders retrieved",
                purchaseService.listPurchaseOrders(supplierId, status, page, size)
        ));
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','STOREKEEPER','ACCOUNTANT','MANAGER')")
    @Operation(summary = "Get purchase order details")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> getPurchaseOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Purchase order retrieved", purchaseService.getPurchaseOrder(id)));
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','STOREKEEPER')")
    @Operation(summary = "Create a new purchase order")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> createPurchaseOrder(
            @Valid @RequestBody CreatePurchaseOrderRequest request
    ) {
        PurchaseOrderResponse created = purchaseService.createPurchaseOrder(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Purchase order created", created));
    }

    @PostMapping("/orders/{id}/receipts")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','STOREKEEPER')")
    @Operation(summary = "Record a goods receipt (GRN) and increment inventory stock")
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> recordGoodsReceipt(
            @PathVariable UUID id,
            @Valid @RequestBody CreateGoodsReceiptRequest request
    ) {
        GoodsReceiptResponse grn = purchaseService.recordGoodsReceipt(id, request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Goods receipt recorded", grn));
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','ACCOUNTANT')")
    @Operation(summary = "Record a payment to a supplier")
    public ResponseEntity<ApiResponse<SupplierPaymentResponse>> recordSupplierPayment(
            @Valid @RequestBody CreateSupplierPaymentRequest request
    ) {
        SupplierPaymentResponse payment = purchaseService.recordSupplierPayment(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Supplier payment recorded", payment));
    }
}
