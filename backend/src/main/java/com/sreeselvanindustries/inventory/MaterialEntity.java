package com.sreeselvanindustries.inventory;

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
@Table(name = "materials")
public class MaterialEntity extends BaseEntity {

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(name = "material_code", nullable = false, unique = true, length = 60)
    private String materialCode;

    @Column(name = "name", nullable = false, length = 180)
    private String name;

    @Column(name = "specification", length = 255)
    private String specification;

    @Column(name = "grade", length = 80)
    private String grade;

    @Column(name = "thickness_mm", precision = 8, scale = 3)
    private BigDecimal thicknessMm;

    @Enumerated(EnumType.STRING)
    @Column(name = "unit_of_measure", nullable = false, length = 30)
    private UnitOfMeasure unitOfMeasure;

    @Column(name = "weight_per_unit_kg", precision = 12, scale = 4)
    private BigDecimal weightPerUnitKg;

    @Column(name = "minimum_stock", nullable = false, precision = 12, scale = 4)
    private BigDecimal minimumStock = BigDecimal.ZERO;

    @Column(name = "reorder_quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal reorderQuantity = BigDecimal.ZERO;

    @Column(name = "last_purchase_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal lastPurchaseRate = BigDecimal.ZERO;

    @Column(name = "material_family", length = 40)
    private String materialFamily;

    @Column(name = "selling_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal sellingRate = BigDecimal.ZERO;

    @Column(name = "selling_unit", nullable = false, length = 30)
    private String sellingUnit = "KG";

    @Column(name = "is_sample_data", nullable = false)
    private boolean isSampleData = false;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }
    public String getMaterialCode() { return materialCode; }
    public void setMaterialCode(String materialCode) { this.materialCode = materialCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSpecification() { return specification; }
    public void setSpecification(String specification) { this.specification = specification; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public BigDecimal getThicknessMm() { return thicknessMm; }
    public void setThicknessMm(BigDecimal thicknessMm) { this.thicknessMm = thicknessMm; }
    public UnitOfMeasure getUnitOfMeasure() { return unitOfMeasure; }
    public void setUnitOfMeasure(UnitOfMeasure unitOfMeasure) { this.unitOfMeasure = unitOfMeasure; }
    public BigDecimal getWeightPerUnitKg() { return weightPerUnitKg; }
    public void setWeightPerUnitKg(BigDecimal weightPerUnitKg) { this.weightPerUnitKg = weightPerUnitKg; }
    public BigDecimal getMinimumStock() { return minimumStock; }
    public void setMinimumStock(BigDecimal minimumStock) { this.minimumStock = minimumStock; }
    public BigDecimal getReorderQuantity() { return reorderQuantity; }
    public void setReorderQuantity(BigDecimal reorderQuantity) { this.reorderQuantity = reorderQuantity; }
    public BigDecimal getLastPurchaseRate() { return lastPurchaseRate; }
    public void setLastPurchaseRate(BigDecimal lastPurchaseRate) { this.lastPurchaseRate = lastPurchaseRate; }
    public String getMaterialFamily() { return materialFamily; }
    public void setMaterialFamily(String materialFamily) { this.materialFamily = materialFamily; }
    public BigDecimal getSellingRate() { return sellingRate; }
    public void setSellingRate(BigDecimal sellingRate) { this.sellingRate = sellingRate; }
    public String getSellingUnit() { return sellingUnit; }
    public void setSellingUnit(String sellingUnit) { this.sellingUnit = sellingUnit; }
    public boolean isSampleData() { return isSampleData; }
    public void setSampleData(boolean sampleData) { isSampleData = sampleData; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
