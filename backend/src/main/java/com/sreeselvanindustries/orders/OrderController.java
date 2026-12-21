package com.sreeselvanindustries.orders;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.orders.OrderDtos.AllocateMaterialRequest;
import com.sreeselvanindustries.orders.OrderDtos.CartCheckoutRequest;
import com.sreeselvanindustries.orders.OrderDtos.CartCheckoutResponse;
import com.sreeselvanindustries.orders.OrderDtos.CreateOrderFromQuotationRequest;
import com.sreeselvanindustries.orders.OrderDtos.MaterialAllocationResponse;
import com.sreeselvanindustries.orders.OrderDtos.OrderResponse;
import com.sreeselvanindustries.orders.OrderDtos.UpdateOrderStatusRequest;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Order confirmation, material stock allocation, and lifecycle status")
public class OrderController {

    private final OrderService orderService;
    private final CartCheckoutService cartCheckoutService;

    public OrderController(OrderService orderService, CartCheckoutService cartCheckoutService) {
        this.orderService = orderService;
        this.cartCheckoutService = cartCheckoutService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','STOREKEEPER','PRODUCTION_SUPERVISOR','SUPERVISOR','CUSTOMER')")
    @Operation(summary = "List orders")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Orders retrieved",
                orderService.listOrders(SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','STOREKEEPER','PRODUCTION_SUPERVISOR','SUPERVISOR','CUSTOMER')")
    @Operation(summary = "Get order detail with work order progress and material allocations")
    public ResponseEntity<ApiResponse<OrderResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Order retrieved",
                orderService.getOrder(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/from-quotation/{quotationId}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Confirm order from an approved/accepted quotation and initiate starter work order")
    public ResponseEntity<ApiResponse<OrderResponse>> createFromQuotation(
            @PathVariable UUID quotationId,
            @RequestBody(required = false) CreateOrderFromQuotationRequest request
    ) {
        OrderResponse created = orderService.createFromQuotation(quotationId, request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Order confirmed", created));
    }

    @PostMapping("/cart-checkout")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Checkout products/raw-materials cart (KG or Sq.ft.), confirm order, issue GST invoice, and pay")
    public ResponseEntity<ApiResponse<CartCheckoutResponse>> cartCheckout(
            @Valid @RequestBody CartCheckoutRequest request
    ) {
        CartCheckoutResponse response = cartCheckoutService.checkoutAndPay(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Order placed, GST invoice generated, and payment recorded", response));
    }

    @PostMapping("/{id}/allocate-materials")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','STOREKEEPER')")
    @Operation(summary = "Reserve raw materials from inventory against an order")
    public ResponseEntity<ApiResponse<MaterialAllocationResponse>> allocateMaterial(
            @PathVariable UUID id,
            @Valid @RequestBody AllocateMaterialRequest request
    ) {
        MaterialAllocationResponse alloc = orderService.allocateMaterial(id, request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Material reserved for order", alloc));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Update order lifecycle status")
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Order status updated",
                orderService.updateStatus(id, request.status(), SecurityUtils.requirePrincipal())
        ));
    }
}
