package com.sreeselvanindustries.aiquotation;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ai_enquiries")
public class AiEnquiryEntity extends BaseEntity {

    @Column(name = "enquiry_number", nullable = false, unique = true, length = 50)
    private String enquiryNumber;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(name = "delivery_address_id")
    private UUID deliveryAddressId;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_channel", nullable = false, length = 30)
    private EnquiryChannel sourceChannel = EnquiryChannel.WEB_FORM;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private EnquiryStatus status = EnquiryStatus.COLLECTING_REQUIREMENTS;

    @Column(name = "product_category_name", length = 120)
    private String productCategoryName;

    @Column(name = "material_preference", length = 120)
    private String materialPreference;

    @Column(name = "design_preference", length = 150)
    private String designPreference;

    @Column(name = "finishing_preference", length = 150)
    private String finishingPreference;

    @Column(name = "installation_required")
    private Boolean installationRequired;

    @Column(name = "delivery_location_text")
    private String deliveryLocationText;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extracted_specs")
    private Map<String, Object> extractedSpecs;

    @Column(name = "is_spec_validated", nullable = false)
    private boolean isSpecValidated = false;

    @Column(name = "assigned_to")
    private UUID assignedTo;

    public String getEnquiryNumber() {
        return enquiryNumber;
    }

    public void setEnquiryNumber(String enquiryNumber) {
        this.enquiryNumber = enquiryNumber;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public void setProjectId(UUID projectId) {
        this.projectId = projectId;
    }

    public UUID getDeliveryAddressId() {
        return deliveryAddressId;
    }

    public void setDeliveryAddressId(UUID deliveryAddressId) {
        this.deliveryAddressId = deliveryAddressId;
    }

    public EnquiryChannel getSourceChannel() {
        return sourceChannel;
    }

    public void setSourceChannel(EnquiryChannel sourceChannel) {
        this.sourceChannel = sourceChannel;
    }

    public EnquiryStatus getStatus() {
        return status;
    }

    public void setStatus(EnquiryStatus status) {
        this.status = status;
    }

    public String getProductCategoryName() {
        return productCategoryName;
    }

    public void setProductCategoryName(String productCategoryName) {
        this.productCategoryName = productCategoryName;
    }

    public String getMaterialPreference() {
        return materialPreference;
    }

    public void setMaterialPreference(String materialPreference) {
        this.materialPreference = materialPreference;
    }

    public String getDesignPreference() {
        return designPreference;
    }

    public void setDesignPreference(String designPreference) {
        this.designPreference = designPreference;
    }

    public String getFinishingPreference() {
        return finishingPreference;
    }

    public void setFinishingPreference(String finishingPreference) {
        this.finishingPreference = finishingPreference;
    }

    public Boolean getInstallationRequired() {
        return installationRequired;
    }

    public void setInstallationRequired(Boolean installationRequired) {
        this.installationRequired = installationRequired;
    }

    public String getDeliveryLocationText() {
        return deliveryLocationText;
    }

    public void setDeliveryLocationText(String deliveryLocationText) {
        this.deliveryLocationText = deliveryLocationText;
    }

    public Map<String, Object> getExtractedSpecs() {
        return extractedSpecs;
    }

    public void setExtractedSpecs(Map<String, Object> extractedSpecs) {
        this.extractedSpecs = extractedSpecs;
    }

    public boolean isSpecValidated() {
        return isSpecValidated;
    }

    public void setSpecValidated(boolean specValidated) {
        isSpecValidated = specValidated;
    }

    public UUID getAssignedTo() {
        return assignedTo;
    }

    public void setAssignedTo(UUID assignedTo) {
        this.assignedTo = assignedTo;
    }
}
