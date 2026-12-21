package com.sreeselvanindustries.deliveries;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.deliveries.DeliveryDtos.ConfirmDeliveryRequest;
import com.sreeselvanindustries.deliveries.DeliveryDtos.CreateVehicleRequest;
import com.sreeselvanindustries.deliveries.DeliveryDtos.DeliveryResponse;
import com.sreeselvanindustries.deliveries.DeliveryDtos.ScheduleDeliveryRequest;
import com.sreeselvanindustries.deliveries.DeliveryDtos.UpdateDeliveryStatusRequest;
import com.sreeselvanindustries.deliveries.DeliveryDtos.VehicleResponse;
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
@RequestMapping("/api/v1/deliveries")
@Tag(name = "Deliveries & Dispatch", description = "Fleet vehicles, weight/distance transport calculation, dispatch tracking, and POD")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping("/vehicles")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "List active dispatch vehicles")
    public ResponseEntity<ApiResponse<List<VehicleResponse>>> listVehicles() {
        return ResponseEntity.ok(ApiResponse.ok("Vehicles retrieved", deliveryService.listVehicles()));
    }

    @PostMapping("/vehicles")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Add a delivery fleet vehicle")
    public ResponseEntity<ApiResponse<VehicleResponse>> createVehicle(@Valid @RequestBody CreateVehicleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle added", deliveryService.createVehicle(request)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR','EMPLOYEE','CUSTOMER')")
    @Operation(summary = "List deliveries")
    public ResponseEntity<ApiResponse<List<DeliveryResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Deliveries retrieved",
                deliveryService.listDeliveries(SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR')")
    @Operation(summary = "Schedule dispatch for an order")
    public ResponseEntity<ApiResponse<DeliveryResponse>> schedule(@Valid @RequestBody ScheduleDeliveryRequest request) {
        DeliveryResponse created = deliveryService.scheduleDelivery(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Delivery scheduled", created));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR','EMPLOYEE')")
    @Operation(summary = "Update dispatch / out-for-delivery status")
    public ResponseEntity<ApiResponse<DeliveryResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDeliveryStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Delivery status updated",
                deliveryService.updateStatus(id, request.status(), request.notes(), SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','PRODUCTION_SUPERVISOR','SUPERVISOR','EMPLOYEE','CUSTOMER')")
    @Operation(summary = "Confirm proof-of-delivery (POD)")
    public ResponseEntity<ApiResponse<DeliveryResponse>> confirmPod(
            @PathVariable UUID id,
            @Valid @RequestBody ConfirmDeliveryRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Proof of delivery confirmed",
                deliveryService.confirmPod(id, request, SecurityUtils.requirePrincipal())
        ));
    }
}
