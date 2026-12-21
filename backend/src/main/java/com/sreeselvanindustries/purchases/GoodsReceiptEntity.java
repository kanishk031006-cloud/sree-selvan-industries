package com.sreeselvanindustries.purchases;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "goods_receipts")
public class GoodsReceiptEntity extends BaseEntity {

    @Column(name = "receipt_number", nullable = false, unique = true, length = 50)
    private String receiptNumber;

    @Column(name = "purchase_order_id", nullable = false)
    private UUID purchaseOrderId;

    @Column(name = "supplier_invoice_no", length = 80)
    private String supplierInvoiceNo;

    @Column(name = "received_date", nullable = false)
    private Instant receivedDate = Instant.now();

    @Column(name = "received_by")
    private UUID receivedBy;

    @Column(name = "remarks")
    private String remarks;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "receipt_items_json", nullable = false)
    private List<Map<String, Object>> receiptItemsJson;

    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }
    public UUID getPurchaseOrderId() { return purchaseOrderId; }
    public void setPurchaseOrderId(UUID purchaseOrderId) { this.purchaseOrderId = purchaseOrderId; }
    public String getSupplierInvoiceNo() { return supplierInvoiceNo; }
    public void setSupplierInvoiceNo(String supplierInvoiceNo) { this.supplierInvoiceNo = supplierInvoiceNo; }
    public Instant getReceivedDate() { return receivedDate; }
    public void setReceivedDate(Instant receivedDate) { this.receivedDate = receivedDate; }
    public UUID getReceivedBy() { return receivedBy; }
    public void setReceivedBy(UUID receivedBy) { this.receivedBy = receivedBy; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public List<Map<String, Object>> getReceiptItemsJson() { return receiptItemsJson; }
    public void setReceiptItemsJson(List<Map<String, Object>> receiptItemsJson) { this.receiptItemsJson = receiptItemsJson; }
}
