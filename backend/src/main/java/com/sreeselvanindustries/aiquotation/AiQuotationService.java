package com.sreeselvanindustries.aiquotation;

import com.sreeselvanindustries.aiquotation.AiQuotationAgentService.AgentOutcome;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AgentStatusResponse;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AiEnquirySummaryResponse;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AiEnquiryThreadResponse;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.AiMessageResponse;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.FollowUpMessageRequest;
import com.sreeselvanindustries.aiquotation.AiQuotationDtos.StartAiEnquiryRequest;
import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.customers.CustomerType;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationResponse;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiQuotationService {

    private final AiEnquiryRepository enquiryRepository;
    private final AiEnquiryMessageRepository messageRepository;
    private final CustomerRepository customerRepository;
    private final AiQuotationAgentService agentService;
    private final AuditService auditService;

    public AiQuotationService(
            AiEnquiryRepository enquiryRepository,
            AiEnquiryMessageRepository messageRepository,
            CustomerRepository customerRepository,
            AiQuotationAgentService agentService,
            AuditService auditService
    ) {
        this.enquiryRepository = enquiryRepository;
        this.messageRepository = messageRepository;
        this.customerRepository = customerRepository;
        this.agentService = agentService;
        this.auditService = auditService;
    }

    public AgentStatusResponse getAgentStatus() {
        return agentService.getStatus();
    }

    @Transactional
    public AiEnquiryThreadResponse startEnquiry(StartAiEnquiryRequest req, SecurityUserPrincipal principal) {
        CustomerEntity customer = resolveCustomer(req, principal);

        AiEnquiryEntity enquiry = new AiEnquiryEntity();
        enquiry.setEnquiryNumber(CodeGenerator.nextCode("ENQ"));
        enquiry.setCustomerId(customer.getId());
        enquiry.setSourceChannel(principal != null ? EnquiryChannel.PORTAL_AI_CHAT : EnquiryChannel.WEB_AI_CHAT);
        enquiry.setStatus(EnquiryStatus.COLLECTING_REQUIREMENTS);
        enquiry.setProductCategoryName(blankToNull(req.productCategoryName()));
        enquiry.setMaterialPreference(blankToNull(req.materialPreference()));
        enquiry.setFinishingPreference(blankToNull(req.finishingPreference()));
        enquiry.setInstallationRequired(req.installationRequired());
        enquiry.setDeliveryLocationText(blankToNull(req.deliveryLocationText()));
        enquiry.setExtractedSpecs(new LinkedHashMap<>());

        AiEnquiryEntity saved = enquiryRepository.save(enquiry);
        return processUserMessage(saved, req.message(), principal);
    }

    @Transactional
    public AiEnquiryThreadResponse addFollowUpMessage(
            UUID enquiryId,
            FollowUpMessageRequest req,
            SecurityUserPrincipal principal
    ) {
        AiEnquiryEntity enquiry = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry not found"));
        return processUserMessage(enquiry, req.message(), principal);
    }

    @Transactional(readOnly = true)
    public PageResponse<AiEnquirySummaryResponse> listEnquiries(int page, int size, SecurityUserPrincipal principal) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        Page<AiEnquiryEntity> result;
        if (isInternalStaff(principal)) {
            result = enquiryRepository.findAllByOrderByCreatedAtDesc(pageable);
        } else {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
            result = enquiryRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId(), pageable);
        }
        return PageResponse.from(result.map(this::toSummary));
    }

    @Transactional(readOnly = true)
    public AiEnquiryThreadResponse getEnquiryThread(UUID enquiryId, SecurityUserPrincipal principal) {
        AiEnquiryEntity enquiry = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry not found"));
        enforceEnquiryReadAccess(enquiry, principal);
        return buildThreadResponse(enquiry);
    }

    @Transactional
    public AiEnquirySummaryResponse markValidated(UUID enquiryId, SecurityUserPrincipal actor) {
        AiEnquiryEntity enquiry = enquiryRepository.findById(enquiryId)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry not found"));
        enquiry.setSpecValidated(true);
        enquiry.setStatus(EnquiryStatus.READY_FOR_PRICING);
        AiEnquiryEntity saved = enquiryRepository.save(enquiry);

        auditService.record(
                actor.getUserId(),
                actor.getRoleCodes().stream().findFirst().orElse("SYSTEM"),
                "AI_ENQUIRY_VALIDATED",
                "AI_ENQUIRY",
                saved.getId(),
                null,
                Map.of("enquiryNumber", saved.getEnquiryNumber()),
                "Validated AI enquiry specifications for " + saved.getEnquiryNumber()
        );
        return toSummary(saved);
    }

    private AiEnquiryThreadResponse processUserMessage(
            AiEnquiryEntity enquiry,
            String rawMessage,
            SecurityUserPrincipal principal
    ) {
        List<AiEnquiryMessageEntity> priorHistory = messageRepository.findByEnquiryIdOrderByCreatedAtAsc(enquiry.getId());

        AiEnquiryMessageEntity userMsg = new AiEnquiryMessageEntity();
        userMsg.setEnquiryId(enquiry.getId());
        userMsg.setSenderRole(EnquirySenderRole.CUSTOMER);
        userMsg.setMessageText(rawMessage.trim());
        messageRepository.save(userMsg);

        Map<String, Object> specs = enquiry.getExtractedSpecs() != null
                ? new LinkedHashMap<>(enquiry.getExtractedSpecs())
                : new LinkedHashMap<>();

        AgentOutcome outcome = agentService.runAgent(enquiry, priorHistory, rawMessage.trim(), specs);
        enquiry.setExtractedSpecs(specs);

        List<String> missing = agentService.computeMissingFields(enquiry, specs);
        if (missing.isEmpty()) {
            enquiry.setStatus(EnquiryStatus.READY_FOR_PRICING);
        }
        enquiryRepository.save(enquiry);

        Map<String, Object> messageMeta = new LinkedHashMap<>(specs);
        messageMeta.put("agentMode", outcome.agentMode());
        messageMeta.put("toolsUsed", outcome.toolsUsed());
        if (outcome.stepQuote() != null) {
            messageMeta.put("stepQuote", outcome.stepQuote());
        }

        AiEnquiryMessageEntity botMsg = new AiEnquiryMessageEntity();
        botMsg.setEnquiryId(enquiry.getId());
        botMsg.setSenderRole(EnquirySenderRole.ASSISTANT);
        botMsg.setMessageText(outcome.replyText());
        botMsg.setStructuredData(messageMeta);
        botMsg.setModelName(outcome.modelName());
        messageRepository.save(botMsg);

        if (principal != null) {
            auditService.record(
                    principal.getUserId(),
                    principal.getRoleCodes().stream().findFirst().orElse("CUSTOMER"),
                    "AI_ENQUIRY_MESSAGE",
                    "AI_ENQUIRY",
                    enquiry.getId(),
                    null,
                    Map.of(
                            "enquiryNumber", enquiry.getEnquiryNumber(),
                            "missingCount", missing.size(),
                            "agentMode", outcome.agentMode(),
                            "modelName", outcome.modelName()
                    ),
                    "Processed AI quotation message for " + enquiry.getEnquiryNumber()
            );
        }

        return buildThreadResponse(enquiry, outcome);
    }

    private CustomerEntity resolveCustomer(StartAiEnquiryRequest req, SecurityUserPrincipal principal) {
        if (principal != null && principal.getCustomerId() != null) {
            return customerRepository.findByIdAndDeletedAtIsNull(principal.getCustomerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        }
        if (req.phone() == null || req.phone().isBlank() || req.fullName() == null || req.fullName().isBlank()) {
            throw new BusinessRuleException("Full name and mobile number are required for guest enquiries");
        }
        String normalizedPhone = PhoneNormalizer.normalize(req.phone());
        return customerRepository
                .findFirstByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNullOrderByCreatedAtDesc(normalizedPhone)
                .orElseGet(() -> {
                    CustomerEntity guest = new CustomerEntity();
                    guest.setCustomerCode(CodeGenerator.nextCode("GST"));
                    guest.setCustomerType(CustomerType.INDIVIDUAL);
                    guest.setGuest(true);
                    guest.setFullName(req.fullName().trim());
                    guest.setPhone(normalizedPhone);
                    return customerRepository.save(guest);
                });
    }

    private AiEnquiryThreadResponse buildThreadResponse(AiEnquiryEntity enquiry) {
        return buildThreadResponse(enquiry, null);
    }

    @SuppressWarnings("unchecked")
    private AiEnquiryThreadResponse buildThreadResponse(AiEnquiryEntity enquiry, AgentOutcome outcome) {
        Map<String, Object> specs = enquiry.getExtractedSpecs() != null ? new LinkedHashMap<>(enquiry.getExtractedSpecs()) : Map.of();
        List<AiEnquiryMessageEntity> rawMessages = messageRepository.findByEnquiryIdOrderByCreatedAtAsc(enquiry.getId());
        List<AiMessageResponse> messages = rawMessages
                .stream()
                .map(m -> new AiMessageResponse(m.getId(), m.getSenderRole(), m.getMessageText(), m.getStructuredData(), m.getCreatedAt()))
                .toList();

        QuoteCalculationResponse quote = outcome != null
                ? outcome.estimatedQuote()
                : agentService.recomputeQuoteFromSpecs(enquiry, new LinkedHashMap<>(specs));

        Map<String, Object> stepQuote = outcome != null ? outcome.stepQuote() : null;
        if (stepQuote == null && specs.get("stepQuote") instanceof Map<?, ?> sqMap) {
            stepQuote = (Map<String, Object>) sqMap;
        }

        String agentMode = outcome != null ? outcome.agentMode() : null;
        String agentModel = outcome != null ? outcome.modelName() : null;
        List<String> toolsUsed = outcome != null ? outcome.toolsUsed() : List.of();
        if (outcome == null) {
            for (int i = rawMessages.size() - 1; i >= 0; i--) {
                AiEnquiryMessageEntity m = rawMessages.get(i);
                if (m.getSenderRole() == EnquirySenderRole.ASSISTANT) {
                    agentModel = m.getModelName();
                    if (m.getStructuredData() != null) {
                        if (m.getStructuredData().get("agentMode") instanceof String s) {
                            agentMode = s;
                        }
                        if (m.getStructuredData().get("toolsUsed") instanceof List<?> list) {
                            toolsUsed = list.stream().map(Object::toString).toList();
                        }
                    }
                    break;
                }
            }
        }

        return new AiEnquiryThreadResponse(
                toSummary(enquiry),
                messages,
                quote,
                agentService.computeMissingFields(enquiry, specs),
                agentMode,
                agentModel,
                toolsUsed,
                stepQuote
        );
    }

    private AiEnquirySummaryResponse toSummary(AiEnquiryEntity e) {
        String customerName = customerRepository.findByIdAndDeletedAtIsNull(e.getCustomerId())
                .map(CustomerEntity::getFullName)
                .orElse("Customer");
        return new AiEnquirySummaryResponse(
                e.getId(),
                e.getEnquiryNumber(),
                e.getCustomerId(),
                customerName,
                e.getSourceChannel(),
                e.getStatus(),
                e.getProductCategoryName(),
                e.getMaterialPreference(),
                e.getFinishingPreference(),
                e.getInstallationRequired(),
                e.getDeliveryLocationText(),
                e.isSpecValidated(),
                e.getExtractedSpecs(),
                e.getCreatedAt()
        );
    }

    private void enforceEnquiryReadAccess(AiEnquiryEntity enquiry, SecurityUserPrincipal principal) {
        if (isInternalStaff(principal)) {
            return;
        }
        CustomerEntity ownCustomer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        if (!enquiry.getCustomerId().equals(ownCustomer.getId())) {
            throw new BusinessRuleException("You do not have access to this AI enquiry");
        }
    }

    private static boolean isInternalStaff(SecurityUserPrincipal principal) {
        return principal.getRoleCodes().stream().anyMatch(r -> !"CUSTOMER".equals(r));
    }

    private static String blankToNull(String val) {
        return val != null && !val.isBlank() ? val.trim() : null;
    }
}
