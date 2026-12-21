package com.sreeselvanindustries.orders;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "material_allocations")
public class MaterialAllocationEntity extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "work_order_id")
    private UUID workOrderId;

    @Column(name = "material_id", nullable = false)
    private UUID materialId;

    @Column(name = "allocated_qty", nullable = false, precision = 12, scale = 4)
    private BigDecimal allocatedQty = BigDecimal.ZERO;

    @Column(name = "consumed_qty", nullable = false, precision = 12, scale = 4)
    private BigDecimal consumedQty = BigDecimal.ZERO;

    @Column(name = "released_qty", nullable = false, precision = 12, scale = 4)
    private BigDecimal releasedQty = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "RESERVED";

    @Column(name = "allocated_by")
    private UUID allocatedBy;

    public UUID getOrderId() { return orderId; }
    public void setOrderId(UUID orderId) { this.orderId = orderId; }
    public UUID getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(UUID workOrderId) { this.workOrderId = workOrderId; }
    public UUID getMaterialId() { return materialId; }
    public void setMaterialId(UUID materialId) { this.materialId = materialId; }
    public BigDecimal getAllocatedQty() { return allocatedQty; }
    public void setAllocatedQty(BigDecimal allocatedQty) { this.allocatedQty = allocatedQty; }
    public BigDecimal getConsumedQty() { return consumedQty; }
    public void setConsumedQty(BigDecimal consumedQty) { this.consumedQty = consumedQty; }
    public BigDecimal getReleasedQty() { return releasedQty; }
    public void setReleasedQty(BigDecimal releasedQty) { this.releasedQty = releasedQty; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public UUID getAllocatedBy() { return allocatedBy; }
    public void setAllocatedBy(UUID allocatedBy) { this.allocatedBy = allocatedBy; }
}
