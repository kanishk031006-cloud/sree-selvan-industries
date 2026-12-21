package com.sreeselvanindustries.products;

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
@Table(name = "fabrication_templates")
public class FabricationTemplateEntity extends BaseEntity {

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "template_code", nullable = false, unique = true, length = 60)
    private String templateCode;

    @Column(name = "template_name", nullable = false, length = 180)
    private String templateName;

    @Column(name = "design_style", length = 100)
    private String designStyle;

    @Column(name = "default_material_type", length = 100)
    private String defaultMaterialType;

    @Column(name = "default_finish_type", length = 100)
    private String defaultFinishType;

    @Column(name = "default_labour_hours", nullable = false, precision = 10, scale = 2)
    private BigDecimal defaultLabourHours = BigDecimal.ZERO;

    @Column(name = "wastage_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal wastagePercent = new BigDecimal("5.00");

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "formula_metadata")
    private Map<String, Object> formulaMetadata;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getDesignStyle() { return designStyle; }
    public void setDesignStyle(String designStyle) { this.designStyle = designStyle; }
    public String getDefaultMaterialType() { return defaultMaterialType; }
    public void setDefaultMaterialType(String defaultMaterialType) { this.defaultMaterialType = defaultMaterialType; }
    public String getDefaultFinishType() { return defaultFinishType; }
    public void setDefaultFinishType(String defaultFinishType) { this.defaultFinishType = defaultFinishType; }
    public BigDecimal getDefaultLabourHours() { return defaultLabourHours; }
    public void setDefaultLabourHours(BigDecimal defaultLabourHours) { this.defaultLabourHours = defaultLabourHours; }
    public BigDecimal getWastagePercent() { return wastagePercent; }
    public void setWastagePercent(BigDecimal wastagePercent) { this.wastagePercent = wastagePercent; }
    public Map<String, Object> getFormulaMetadata() { return formulaMetadata; }
    public void setFormulaMetadata(Map<String, Object> formulaMetadata) { this.formulaMetadata = formulaMetadata; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
