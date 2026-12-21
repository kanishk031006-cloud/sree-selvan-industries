package com.sreeselvanindustries.quotations;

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
@Table(name = "quotations")
public class QuotationEntity extends BaseEntity {

    @Column(name = "quotation_number", nullable = false, unique = true, length = 50)
    private String quotationNumber;

    @Column(name = "enquiry_id")
    private UUID enquiryId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(name = "delivery_address_id")
    private UUID deliveryAddressId;

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Column(name = "status", nullable = false, length = 40)
    private String status = "DRAFT";

    @Column(name = "pricing_summary_mode", nullable = false, length = 30)
    private String pricingSummaryMode = "HYBRID";

    @Column(name = "material_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal materialCost = BigDecimal.ZERO;

    @Column(name = "labour_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal labourCost = BigDecimal.ZERO;

    @Column(name = "cutting_charges", nullable = false, precision = 14, scale = 2)
    private BigDecimal cuttingCharges = BigDecimal.ZERO;

    @Column(name = "welding_charges", nullable = false, precision = 14, scale = 2)
    private BigDecimal weldingCharges = BigDecimal.ZERO;

    @Column(name = "finishing_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal finishingCost = BigDecimal.ZERO;

    @Column(name = "painting_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal paintingCost = BigDecimal.ZERO;

    @Column(name = "installation_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal installationCost = BigDecimal.ZERO;

    @Column(name = "wastage_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal wastageCost = BigDecimal.ZERO;

    @Column(name = "other_charges", nullable = false, precision = 14, scale = 2)
    private BigDecimal otherCharges = BigDecimal.ZERO;

    @Column(name = "transport_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal transportCost = BigDecimal.ZERO;

    @Column(name = "is_transport_estimated", nullable = false)
    private boolean isTransportEstimated = true;

    @Column(name = "estimated_total_weight_kg", nullable = false, precision = 12, scale = 4)
    private BigDecimal estimatedTotalWeightKg = BigDecimal.ZERO;

    @Column(name = "estimated_distance_km", precision = 10, scale = 2)
    private BigDecimal estimatedDistanceKm;

    @Column(name = "subtotal_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "taxable_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal taxableAmount = BigDecimal.ZERO;

    @Column(name = "gst_rate_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal gstRatePercent = new BigDecimal("18.00");

    @Column(name = "gst_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal gstAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(name = "terms_and_conditions")
    private String termsAndConditions;

    @Column(name = "customer_notes")
    private String customerNotes;

    @Column(name = "internal_notes")
    private String internalNotes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rate_snapshot_json", nullable = false)
    private Map<String, Object> rateSnapshotJson = Map.of();

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "customer_responded_at")
    private Instant customerRespondedAt;

    @Column(name = "customer_feedback")
    private String customerFeedback;

    public String getQuotationNumber() { return quotationNumber; }
    public void setQuotationNumber(String quotationNumber) { this.quotationNumber = quotationNumber; }
    public UUID getEnquiryId() { return enquiryId; }
    public void setEnquiryId(UUID enquiryId) { this.enquiryId = enquiryId; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public UUID getDeliveryAddressId() { return deliveryAddressId; }
    public void setDeliveryAddressId(UUID deliveryAddressId) { this.deliveryAddressId = deliveryAddressId; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPricingSummaryMode() { return pricingSummaryMode; }
    public void setPricingSummaryMode(String pricingSummaryMode) { this.pricingSummaryMode = pricingSummaryMode; }
    public BigDecimal getMaterialCost() { return materialCost; }
    public void setMaterialCost(BigDecimal materialCost) { this.materialCost = materialCost; }
    public BigDecimal getLabourCost() { return labourCost; }
    public void setLabourCost(BigDecimal labourCost) { this.labourCost = labourCost; }
    public BigDecimal getCuttingCharges() { return cuttingCharges; }
    public void setCuttingCharges(BigDecimal cuttingCharges) { this.cuttingCharges = cuttingCharges; }
    public BigDecimal getWeldingCharges() { return weldingCharges; }
    public void setWeldingCharges(BigDecimal weldingCharges) { this.weldingCharges = weldingCharges; }
    public BigDecimal getFinishingCost() { return finishingCost; }
    public void setFinishingCost(BigDecimal finishingCost) { this.finishingCost = finishingCost; }
    public BigDecimal getPaintingCost() { return paintingCost; }
    public void setPaintingCost(BigDecimal paintingCost) { this.paintingCost = paintingCost; }
    public BigDecimal getInstallationCost() { return installationCost; }
    public void setInstallationCost(BigDecimal installationCost) { this.installationCost = installationCost; }
    public BigDecimal getWastageCost() { return wastageCost; }
    public void setWastageCost(BigDecimal wastageCost) { this.wastageCost = wastageCost; }
    public BigDecimal getOtherCharges() { return otherCharges; }
    public void setOtherCharges(BigDecimal otherCharges) { this.otherCharges = otherCharges; }
    public BigDecimal getTransportCost() { return transportCost; }
    public void setTransportCost(BigDecimal transportCost) { this.transportCost = transportCost; }
    public boolean isTransportEstimated() { return isTransportEstimated; }
    public void setTransportEstimated(boolean transportEstimated) { isTransportEstimated = transportEstimated; }
    public BigDecimal getEstimatedTotalWeightKg() { return estimatedTotalWeightKg; }
    public void setEstimatedTotalWeightKg(BigDecimal estimatedTotalWeightKg) { this.estimatedTotalWeightKg = estimatedTotalWeightKg; }
    public BigDecimal getEstimatedDistanceKm() { return estimatedDistanceKm; }
    public void setEstimatedDistanceKm(BigDecimal estimatedDistanceKm) { this.estimatedDistanceKm = estimatedDistanceKm; }
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    public void setSubtotalAmount(BigDecimal subtotalAmount) { this.subtotalAmount = subtotalAmount; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }
    public BigDecimal getTaxableAmount() { return taxableAmount; }
    public void setTaxableAmount(BigDecimal taxableAmount) { this.taxableAmount = taxableAmount; }
    public BigDecimal getGstRatePercent() { return gstRatePercent; }
    public void setGstRatePercent(BigDecimal gstRatePercent) { this.gstRatePercent = gstRatePercent; }
    public BigDecimal getGstAmount() { return gstAmount; }
    public void setGstAmount(BigDecimal gstAmount) { this.gstAmount = gstAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public LocalDate getValidUntil() { return validUntil; }
    public void setValidUntil(LocalDate validUntil) { this.validUntil = validUntil; }
    public String getTermsAndConditions() { return termsAndConditions; }
    public void setTermsAndConditions(String termsAndConditions) { this.termsAndConditions = termsAndConditions; }
    public String getCustomerNotes() { return customerNotes; }
    public void setCustomerNotes(String customerNotes) { this.customerNotes = customerNotes; }
    public String getInternalNotes() { return internalNotes; }
    public void setInternalNotes(String internalNotes) { this.internalNotes = internalNotes; }
    public Map<String, Object> getRateSnapshotJson() { return rateSnapshotJson; }
    public void setRateSnapshotJson(Map<String, Object> rateSnapshotJson) { this.rateSnapshotJson = rateSnapshotJson; }
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
    public UUID getApprovedBy() { return approvedBy; }
    public void setApprovedBy(UUID approvedBy) { this.approvedBy = approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public Instant getCustomerRespondedAt() { return customerRespondedAt; }
    public void setCustomerRespondedAt(Instant customerRespondedAt) { this.customerRespondedAt = customerRespondedAt; }
    public String getCustomerFeedback() { return customerFeedback; }
    public void setCustomerFeedback(String customerFeedback) { this.customerFeedback = customerFeedback; }
}
