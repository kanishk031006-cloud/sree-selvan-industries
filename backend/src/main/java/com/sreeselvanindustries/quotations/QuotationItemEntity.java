package com.sreeselvanindustries.quotations;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "quotation_items")
public class QuotationItemEntity extends BaseEntity {

    @Column(name = "quotation_id", nullable = false)
    private UUID quotationId;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "template_id")
    private UUID templateId;

    @Column(name = "item_name", nullable = false, length = 180)
    private String itemName;

    @Column(name = "description")
    private String description;

    @Column(name = "pricing_method", nullable = false, length = 30)
    private String pricingMethod = "AREA_BASED";

    @Column(name = "width_ft", precision = 10, scale = 4)
    private BigDecimal widthFt;

    @Column(name = "height_ft", precision = 10, scale = 4)
    private BigDecimal heightFt;

    @Column(name = "area_sqft_per_unit", precision = 12, scale = 4)
    private BigDecimal areaSqftPerUnit;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal quantity = BigDecimal.ONE;

    @Column(name = "total_area_sqft", precision = 12, scale = 4)
    private BigDecimal totalAreaSqft;

    @Column(name = "estimated_weight_kg", precision = 12, scale = 4)
    private BigDecimal estimatedWeightKg;

    @Column(name = "material_preference", length = 120)
    private String materialPreference;

    @Column(name = "design_spec", length = 150)
    private String designSpec;

    @Column(name = "finish_spec", length = 150)
    private String finishSpec;

    @Column(name = "installation_req", nullable = false)
    private boolean installationReq = false;

    @Column(name = "unit_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitRate = BigDecimal.ZERO;

    @Column(name = "material_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal materialCost = BigDecimal.ZERO;

    @Column(name = "labour_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal labourCost = BigDecimal.ZERO;

    @Column(name = "finishing_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal finishingCost = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rate_snapshot_json", nullable = false)
    private Map<String, Object> rateSnapshotJson = Map.of();

    public UUID getQuotationId() { return quotationId; }
    public void setQuotationId(UUID quotationId) { this.quotationId = quotationId; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public UUID getTemplateId() { return templateId; }
    public void setTemplateId(UUID templateId) { this.templateId = templateId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPricingMethod() { return pricingMethod; }
    public void setPricingMethod(String pricingMethod) { this.pricingMethod = pricingMethod; }
    public BigDecimal getWidthFt() { return widthFt; }
    public void setWidthFt(BigDecimal widthFt) { this.widthFt = widthFt; }
    public BigDecimal getHeightFt() { return heightFt; }
    public void setHeightFt(BigDecimal heightFt) { this.heightFt = heightFt; }
    public BigDecimal getAreaSqftPerUnit() { return areaSqftPerUnit; }
    public void setAreaSqftPerUnit(BigDecimal areaSqftPerUnit) { this.areaSqftPerUnit = areaSqftPerUnit; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getTotalAreaSqft() { return totalAreaSqft; }
    public void setTotalAreaSqft(BigDecimal totalAreaSqft) { this.totalAreaSqft = totalAreaSqft; }
    public BigDecimal getEstimatedWeightKg() { return estimatedWeightKg; }
    public void setEstimatedWeightKg(BigDecimal estimatedWeightKg) { this.estimatedWeightKg = estimatedWeightKg; }
    public String getMaterialPreference() { return materialPreference; }
    public void setMaterialPreference(String materialPreference) { this.materialPreference = materialPreference; }
    public String getDesignSpec() { return designSpec; }
    public void setDesignSpec(String designSpec) { this.designSpec = designSpec; }
    public String getFinishSpec() { return finishSpec; }
    public void setFinishSpec(String finishSpec) { this.finishSpec = finishSpec; }
    public boolean isInstallationReq() { return installationReq; }
    public void setInstallationReq(boolean installationReq) { this.installationReq = installationReq; }
    public BigDecimal getUnitRate() { return unitRate; }
    public void setUnitRate(BigDecimal unitRate) { this.unitRate = unitRate; }
    public BigDecimal getMaterialCost() { return materialCost; }
    public void setMaterialCost(BigDecimal materialCost) { this.materialCost = materialCost; }
    public BigDecimal getLabourCost() { return labourCost; }
    public void setLabourCost(BigDecimal labourCost) { this.labourCost = labourCost; }
    public BigDecimal getFinishingCost() { return finishingCost; }
    public void setFinishingCost(BigDecimal finishingCost) { this.finishingCost = finishingCost; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    public Map<String, Object> getRateSnapshotJson() { return rateSnapshotJson; }
    public void setRateSnapshotJson(Map<String, Object> rateSnapshotJson) { this.rateSnapshotJson = rateSnapshotJson; }
}
