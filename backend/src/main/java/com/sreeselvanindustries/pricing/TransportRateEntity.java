package com.sreeselvanindustries.pricing;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transport_rates")
public class TransportRateEntity extends BaseEntity {

    @Column(name = "rate_code", nullable = false, unique = true, length = 60)
    private String rateCode;

    @Column(name = "vehicle_type", nullable = false, length = 60)
    private String vehicleType;

    @Column(name = "min_weight_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal minWeightKg = BigDecimal.ZERO;

    @Column(name = "max_weight_kg", nullable = false, precision = 12, scale = 2)
    private BigDecimal maxWeightKg = new BigDecimal("5000.00");

    @Column(name = "rate_per_kg_per_km", nullable = false, precision = 10, scale = 4)
    private BigDecimal ratePerKgPerKm = BigDecimal.ZERO;

    @Column(name = "minimum_charge", nullable = false, precision = 14, scale = 2)
    private BigDecimal minimumCharge = BigDecimal.ZERO;

    @Column(name = "loading_charge", nullable = false, precision = 14, scale = 2)
    private BigDecimal loadingCharge = BigDecimal.ZERO;

    @Column(name = "unloading_charge", nullable = false, precision = 14, scale = 2)
    private BigDecimal unloadingCharge = BigDecimal.ZERO;

    @Column(name = "trip_mode", nullable = false, length = 20)
    private String tripMode = "ONE_WAY";

    @Column(name = "return_multiplier", nullable = false, precision = 4, scale = 2)
    private BigDecimal returnMultiplier = BigDecimal.ONE;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom = Instant.now();

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "updated_by")
    private UUID updatedBy;

    public String getRateCode() { return rateCode; }
    public void setRateCode(String rateCode) { this.rateCode = rateCode; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public BigDecimal getMinWeightKg() { return minWeightKg; }
    public void setMinWeightKg(BigDecimal minWeightKg) { this.minWeightKg = minWeightKg; }
    public BigDecimal getMaxWeightKg() { return maxWeightKg; }
    public void setMaxWeightKg(BigDecimal maxWeightKg) { this.maxWeightKg = maxWeightKg; }
    public BigDecimal getRatePerKgPerKm() { return ratePerKgPerKm; }
    public void setRatePerKgPerKm(BigDecimal ratePerKgPerKm) { this.ratePerKgPerKm = ratePerKgPerKm; }
    public BigDecimal getMinimumCharge() { return minimumCharge; }
    public void setMinimumCharge(BigDecimal minimumCharge) { this.minimumCharge = minimumCharge; }
    public BigDecimal getLoadingCharge() { return loadingCharge; }
    public void setLoadingCharge(BigDecimal loadingCharge) { this.loadingCharge = loadingCharge; }
    public BigDecimal getUnloadingCharge() { return unloadingCharge; }
    public void setUnloadingCharge(BigDecimal unloadingCharge) { this.unloadingCharge = unloadingCharge; }
    public String getTripMode() { return tripMode; }
    public void setTripMode(String tripMode) { this.tripMode = tripMode; }
    public BigDecimal getReturnMultiplier() { return returnMultiplier; }
    public void setReturnMultiplier(BigDecimal returnMultiplier) { this.returnMultiplier = returnMultiplier; }
    public Instant getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(Instant effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public Instant getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(Instant effectiveTo) { this.effectiveTo = effectiveTo; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public UUID getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(UUID updatedBy) { this.updatedBy = updatedBy; }
}
