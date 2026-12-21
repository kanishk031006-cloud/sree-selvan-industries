package com.sreeselvanindustries.deliveries;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "deliveries")
public class DeliveryEntity extends BaseEntity {

    @Column(name = "delivery_number", nullable = false, unique = true, length = 50)
    private String deliveryNumber;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "vehicle_id")
    private UUID vehicleId;

    @Column(name = "assigned_driver_emp_id")
    private UUID assignedDriverEmpId;

    @Column(name = "delivery_person_name", length = 150)
    private String deliveryPersonName;

    @Column(name = "delivery_person_phone", length = 20)
    private String deliveryPersonPhone;

    @Column(name = "status", nullable = false, length = 40)
    private String status = "PENDING_DISPATCH";

    @Column(name = "estimated_weight_kg", precision = 12, scale = 4)
    private BigDecimal estimatedWeightKg;

    @Column(name = "final_dispatch_weight_kg", precision = 12, scale = 4)
    private BigDecimal finalDispatchWeightKg;

    @Column(name = "final_transport_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal finalTransportAmount = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "transport_calc_snapshot")
    private Map<String, Object> transportCalcSnapshot;

    @Column(name = "dispatch_date")
    private Instant dispatchDate;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(name = "actual_delivery_date")
    private Instant actualDeliveryDate;

    @Column(name = "delivery_notes")
    private String deliveryNotes;

    public String getDeliveryNumber() { return deliveryNumber; }
    public void setDeliveryNumber(String deliveryNumber) { this.deliveryNumber = deliveryNumber; }
    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public UUID getVehicleId() { return vehicleId; }
    public void setVehicleId(UUID vehicleId) { this.vehicleId = vehicleId; }
    public UUID getAssignedDriverEmpId() { return assignedDriverEmpId; }
    public void setAssignedDriverEmpId(UUID assignedDriverEmpId) { this.assignedDriverEmpId = assignedDriverEmpId; }
    public String getDeliveryPersonName() { return deliveryPersonName; }
    public void setDeliveryPersonName(String deliveryPersonName) { this.deliveryPersonName = deliveryPersonName; }
    public String getDeliveryPersonPhone() { return deliveryPersonPhone; }
    public void setDeliveryPersonPhone(String deliveryPersonPhone) { this.deliveryPersonPhone = deliveryPersonPhone; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getEstimatedWeightKg() { return estimatedWeightKg; }
    public void setEstimatedWeightKg(BigDecimal estimatedWeightKg) { this.estimatedWeightKg = estimatedWeightKg; }
    public BigDecimal getFinalDispatchWeightKg() { return finalDispatchWeightKg; }
    public void setFinalDispatchWeightKg(BigDecimal finalDispatchWeightKg) { this.finalDispatchWeightKg = finalDispatchWeightKg; }
    public BigDecimal getFinalTransportAmount() { return finalTransportAmount; }
    public void setFinalTransportAmount(BigDecimal finalTransportAmount) { this.finalTransportAmount = finalTransportAmount; }
    public Map<String, Object> getTransportCalcSnapshot() { return transportCalcSnapshot; }
    public void setTransportCalcSnapshot(Map<String, Object> transportCalcSnapshot) { this.transportCalcSnapshot = transportCalcSnapshot; }
    public Instant getDispatchDate() { return dispatchDate; }
    public void setDispatchDate(Instant dispatchDate) { this.dispatchDate = dispatchDate; }
    public LocalDate getExpectedDeliveryDate() { return expectedDeliveryDate; }
    public void setExpectedDeliveryDate(LocalDate expectedDeliveryDate) { this.expectedDeliveryDate = expectedDeliveryDate; }
    public Instant getActualDeliveryDate() { return actualDeliveryDate; }
    public void setActualDeliveryDate(Instant actualDeliveryDate) { this.actualDeliveryDate = actualDeliveryDate; }
    public String getDeliveryNotes() { return deliveryNotes; }
    public void setDeliveryNotes(String deliveryNotes) { this.deliveryNotes = deliveryNotes; }
}
