package com.sreeselvanindustries.orders;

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
@Table(name = "order_items")
public class OrderItemEntity extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "quotation_item_id")
    private UUID quotationItemId;

    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "item_name", nullable = false, length = 180)
    private String itemName;

    @Column(name = "description")
    private String description;

    @Column(name = "width_ft", precision = 10, scale = 4)
    private BigDecimal widthFt;

    @Column(name = "height_ft", precision = 10, scale = 4)
    private BigDecimal heightFt;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 4)
    private BigDecimal quantity = BigDecimal.ONE;

    @Column(name = "estimated_weight_kg", precision = 12, scale = 4)
    private BigDecimal estimatedWeightKg;

    @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal lineTotal = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "spec_snapshot_json", nullable = false)
    private Map<String, Object> specSnapshotJson = Map.of();

    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public UUID getQuotationItemId() { return quotationItemId; }
    public void setQuotationItemId(UUID quotationItemId) { this.quotationItemId = quotationItemId; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getWidthFt() { return widthFt; }
    public void setWidthFt(BigDecimal widthFt) { this.widthFt = widthFt; }
    public BigDecimal getHeightFt() { return heightFt; }
    public void setHeightFt(BigDecimal heightFt) { this.heightFt = heightFt; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getEstimatedWeightKg() { return estimatedWeightKg; }
    public void setEstimatedWeightKg(BigDecimal estimatedWeightKg) { this.estimatedWeightKg = estimatedWeightKg; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    public Map<String, Object> getSpecSnapshotJson() { return specSnapshotJson; }
    public void setSpecSnapshotJson(Map<String, Object> specSnapshotJson) { this.specSnapshotJson = specSnapshotJson; }
}
