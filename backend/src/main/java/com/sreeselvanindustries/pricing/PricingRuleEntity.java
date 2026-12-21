package com.sreeselvanindustries.pricing;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pricing_rules")
public class PricingRuleEntity extends BaseEntity {

    @Column(name = "rule_code", nullable = false, unique = true, length = 60)
    private String ruleCode;

    @Column(name = "rule_name", nullable = false, length = 150)
    private String ruleName;

    @Column(name = "product_category_id")
    private UUID productCategoryId;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "pricing_method", nullable = false, length = 30)
    private String pricingMethod = "AREA_BASED";

    @Column(name = "area_rate_per_sqft", precision = 14, scale = 2)
    private BigDecimal areaRatePerSqft = new BigDecimal("420.00");

    @Column(name = "wastage_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal wastagePercent = new BigDecimal("5.00");

    @Column(name = "gst_rate_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal gstRatePercent = new BigDecimal("18.00");

    @Column(name = "discount_cap_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountCapPercent = new BigDecimal("10.00");

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom = Instant.now();

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_by")
    private UUID createdBy;

    public String getRuleCode() { return ruleCode; }
    public void setRuleCode(String ruleCode) { this.ruleCode = ruleCode; }
    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public UUID getProductCategoryId() { return productCategoryId; }
    public void setProductCategoryId(UUID productCategoryId) { this.productCategoryId = productCategoryId; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public String getPricingMethod() { return pricingMethod; }
    public void setPricingMethod(String pricingMethod) { this.pricingMethod = pricingMethod; }
    public BigDecimal getAreaRatePerSqft() { return areaRatePerSqft; }
    public void setAreaRatePerSqft(BigDecimal areaRatePerSqft) { this.areaRatePerSqft = areaRatePerSqft; }
    public BigDecimal getWastagePercent() { return wastagePercent; }
    public void setWastagePercent(BigDecimal wastagePercent) { this.wastagePercent = wastagePercent; }
    public BigDecimal getGstRatePercent() { return gstRatePercent; }
    public void setGstRatePercent(BigDecimal gstRatePercent) { this.gstRatePercent = gstRatePercent; }
    public BigDecimal getDiscountCapPercent() { return discountCapPercent; }
    public void setDiscountCapPercent(BigDecimal discountCapPercent) { this.discountCapPercent = discountCapPercent; }
    public Instant getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(Instant effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
}
