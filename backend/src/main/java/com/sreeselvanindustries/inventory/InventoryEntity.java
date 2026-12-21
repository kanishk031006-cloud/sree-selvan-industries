package com.sreeselvanindustries.inventory;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory")
public class InventoryEntity extends BaseEntity {

    @Column(name = "material_id", nullable = false, unique = true)
    private UUID materialId;

    @Column(name = "available_stock", nullable = false, precision = 12, scale = 4)
    private BigDecimal availableStock = BigDecimal.ZERO;

    @Column(name = "reserved_stock", nullable = false, precision = 12, scale = 4)
    private BigDecimal reservedStock = BigDecimal.ZERO;

    @Column(name = "consumed_stock", nullable = false, precision = 12, scale = 4)
    private BigDecimal consumedStock = BigDecimal.ZERO;

    @Column(name = "warehouse_loc", length = 100)
    private String warehouseLoc;

    @Version
    @Column(name = "version", nullable = false)
    private long version = 0;

    @Column(name = "last_audited_at")
    private Instant lastAuditedAt;

    public UUID getMaterialId() { return materialId; }
    public void setMaterialId(UUID materialId) { this.materialId = materialId; }
    public BigDecimal getAvailableStock() { return availableStock; }
    public void setAvailableStock(BigDecimal availableStock) { this.availableStock = availableStock; }
    public BigDecimal getReservedStock() { return reservedStock; }
    public void setReservedStock(BigDecimal reservedStock) { this.reservedStock = reservedStock; }
    public BigDecimal getConsumedStock() { return consumedStock; }
    public void setConsumedStock(BigDecimal consumedStock) { this.consumedStock = consumedStock; }
    public String getWarehouseLoc() { return warehouseLoc; }
    public void setWarehouseLoc(String warehouseLoc) { this.warehouseLoc = warehouseLoc; }
    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
    public Instant getLastAuditedAt() { return lastAuditedAt; }
    public void setLastAuditedAt(Instant lastAuditedAt) { this.lastAuditedAt = lastAuditedAt; }
}
