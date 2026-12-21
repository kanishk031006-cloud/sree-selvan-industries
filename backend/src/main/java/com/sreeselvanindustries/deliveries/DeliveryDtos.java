package com.sreeselvanindustries.deliveries;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DeliveryDtos {

    private DeliveryDtos() {
    }

    public record CreateVehicleRequest(
            @NotBlank String registrationNumber,
            @NotBlank String vehicleType,
            String modelName,
            @NotNull @DecimalMin("100") BigDecimal capacityKg,
            String driverName,
            String driverPhone
    ) {
    }

    public record VehicleResponse(
            UUID id,
            String registrationNumber,
            String vehicleType,
            String modelName,
            BigDecimal capacityKg,
            String driverName,
            String driverPhone,
            boolean active
    ) {
    }

    public record ScheduleDeliveryRequest(
            @NotNull UUID orderId,
            UUID vehicleId,
            String deliveryPersonName,
            String deliveryPersonPhone,
            @DecimalMin("0") BigDecimal dispatchWeightKg,
            @DecimalMin("0") BigDecimal distanceKm,
            LocalDate expectedDeliveryDate,
            String deliveryNotes
    ) {
    }

    public record UpdateDeliveryStatusRequest(
            @NotBlank String status,
            String notes
    ) {
    }

    public record ConfirmDeliveryRequest(
            @NotBlank String receivedByName,
            String receivedByPhone,
            String remarks
    ) {
    }

    public record DeliveryHistoryResponse(
            UUID id,
            String status,
            String notes,
            Instant changedAt
    ) {
    }

    public record DeliveryConfirmationResponse(
            String receivedByName,
            String receivedByPhone,
            Instant confirmedAt,
            String remarks
    ) {
    }

    public record DeliveryResponse(
            UUID id,
            String deliveryNumber,
            UUID orderId,
            String orderNumber,
            UUID customerId,
            String customerName,
            UUID vehicleId,
            String vehicleRegistration,
            String deliveryPersonName,
            String deliveryPersonPhone,
            String status,
            BigDecimal estimatedWeightKg,
            BigDecimal finalDispatchWeightKg,
            BigDecimal finalTransportAmount,
            Instant dispatchDate,
            LocalDate expectedDeliveryDate,
            Instant actualDeliveryDate,
            String deliveryNotes,
            DeliveryConfirmationResponse confirmation,
            List<DeliveryHistoryResponse> history,
            Instant createdAt
    ) {
    }
}
