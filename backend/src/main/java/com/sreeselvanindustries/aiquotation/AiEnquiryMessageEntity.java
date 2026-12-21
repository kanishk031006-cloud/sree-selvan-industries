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
@Table(name = "ai_enquiry_messages")
public class AiEnquiryMessageEntity extends BaseEntity {

    @Column(name = "enquiry_id", nullable = false)
    private UUID enquiryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "sender_role", nullable = false, length = 20)
    private EnquirySenderRole senderRole;

    @Column(name = "message_text", nullable = false, columnDefinition = "TEXT")
    private String messageText;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "structured_data")
    private Map<String, Object> structuredData;

    @Column(name = "model_name", length = 80)
    private String modelName;

    public UUID getEnquiryId() {
        return enquiryId;
    }

    public void setEnquiryId(UUID enquiryId) {
        this.enquiryId = enquiryId;
    }

    public EnquirySenderRole getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(EnquirySenderRole senderRole) {
        this.senderRole = senderRole;
    }

    public String getMessageText() {
        return messageText;
    }

    public void setMessageText(String messageText) {
        this.messageText = messageText;
    }

    public Map<String, Object> getStructuredData() {
        return structuredData;
    }

    public void setStructuredData(Map<String, Object> structuredData) {
        this.structuredData = structuredData;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }
}
