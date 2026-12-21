package com.sreeselvanindustries.products;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products")
public class ProductEntity extends BaseEntity {

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(name = "sku", nullable = false, unique = true, length = 60)
    private String sku;

    @Column(name = "name", nullable = false, length = 180)
    private String name;

    @Column(name = "slug", nullable = false, unique = true, length = 180)
    private String slug;

    @Column(name = "short_description", length = 400)
    private String shortDescription;

    @Column(name = "description")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_method", nullable = false, length = 30)
    private PricingMethod pricingMethod = PricingMethod.AREA_BASED;

    @Column(name = "is_customizable", nullable = false)
    private boolean isCustomizable = true;

    @Column(name = "default_width_ft", precision = 10, scale = 4)
    private BigDecimal defaultWidthFt;

    @Column(name = "default_height_ft", precision = 10, scale = 4)
    private BigDecimal defaultHeightFt;

    @Column(name = "estimated_weight_kg", precision = 12, scale = 4)
    private BigDecimal estimatedWeightKg;

    @Column(name = "hsn_sac_code", length = 20)
    private String hsnSacCode;

    @Column(name = "gst_rate_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal gstRatePercent = new BigDecimal("18.00");

    @Column(name = "material_type", length = 60)
    private String materialType;

    @Column(name = "size_spec", length = 120)
    private String sizeSpec;

    @Column(name = "thickness_mm", precision = 8, scale = 3)
    private BigDecimal thicknessMm;

    @Column(name = "price_unit", nullable = false, length = 40)
    private String priceUnit = "SQFT";

    @Column(name = "purchase_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal purchasePrice = BigDecimal.ZERO;

    @Column(name = "selling_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal sellingPrice = BigDecimal.ZERO;

    @Column(name = "price_per_kg", nullable = false, precision = 14, scale = 2)
    private BigDecimal pricePerKg = BigDecimal.ZERO;

    @Column(name = "price_per_sqft", nullable = false, precision = 14, scale = 2)
    private BigDecimal pricePerSqft = BigDecimal.ZERO;

    @Column(name = "catalog_group", nullable = false, length = 30)
    private String catalogGroup = "FINISHED";

    @Column(name = "stock_quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal stockQuantity = BigDecimal.ZERO;

    @Column(name = "is_featured", nullable = false)
    private boolean isFeatured = false;

    @Column(name = "is_sample_data", nullable = false)
    private boolean isSampleData = false;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public PricingMethod getPricingMethod() { return pricingMethod; }
    public void setPricingMethod(PricingMethod pricingMethod) { this.pricingMethod = pricingMethod; }
    public boolean isCustomizable() { return isCustomizable; }
    public void setCustomizable(boolean customizable) { isCustomizable = customizable; }
    public BigDecimal getDefaultWidthFt() { return defaultWidthFt; }
    public void setDefaultWidthFt(BigDecimal defaultWidthFt) { this.defaultWidthFt = defaultWidthFt; }
    public BigDecimal getDefaultHeightFt() { return defaultHeightFt; }
    public void setDefaultHeightFt(BigDecimal defaultHeightFt) { this.defaultHeightFt = defaultHeightFt; }
    public BigDecimal getEstimatedWeightKg() { return estimatedWeightKg; }
    public void setEstimatedWeightKg(BigDecimal estimatedWeightKg) { this.estimatedWeightKg = estimatedWeightKg; }
    public String getHsnSacCode() { return hsnSacCode; }
    public void setHsnSacCode(String hsnSacCode) { this.hsnSacCode = hsnSacCode; }
    public BigDecimal getGstRatePercent() { return gstRatePercent; }
    public void setGstRatePercent(BigDecimal gstRatePercent) { this.gstRatePercent = gstRatePercent; }
    public String getMaterialType() { return materialType; }
    public void setMaterialType(String materialType) { this.materialType = materialType; }
    public String getSizeSpec() { return sizeSpec; }
    public void setSizeSpec(String sizeSpec) { this.sizeSpec = sizeSpec; }
    public BigDecimal getThicknessMm() { return thicknessMm; }
    public void setThicknessMm(BigDecimal thicknessMm) { this.thicknessMm = thicknessMm; }
    public String getPriceUnit() { return priceUnit; }
    public void setPriceUnit(String priceUnit) { this.priceUnit = priceUnit; }
    public BigDecimal getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(BigDecimal purchasePrice) { this.purchasePrice = purchasePrice; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
    public BigDecimal getPricePerKg() { return pricePerKg; }
    public void setPricePerKg(BigDecimal pricePerKg) { this.pricePerKg = pricePerKg; }
    public BigDecimal getPricePerSqft() { return pricePerSqft; }
    public void setPricePerSqft(BigDecimal pricePerSqft) { this.pricePerSqft = pricePerSqft; }
    public String getCatalogGroup() { return catalogGroup; }
    public void setCatalogGroup(String catalogGroup) { this.catalogGroup = catalogGroup; }
    public BigDecimal getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(BigDecimal stockQuantity) { this.stockQuantity = stockQuantity; }
    public boolean isFeatured() { return isFeatured; }
    public void setFeatured(boolean featured) { isFeatured = featured; }
    public boolean isSampleData() { return isSampleData; }
    public void setSampleData(boolean sampleData) { isSampleData = sampleData; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
