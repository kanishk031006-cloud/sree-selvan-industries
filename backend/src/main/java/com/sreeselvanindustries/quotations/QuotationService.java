package com.sreeselvanindustries.quotations;

import com.sreeselvanindustries.aiquotation.AiEnquiryEntity;
import com.sreeselvanindustries.aiquotation.AiEnquiryRepository;
import com.sreeselvanindustries.aiquotation.EnquiryStatus;
import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.notifications.NotificationService;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationRequest;
import com.sreeselvanindustries.pricing.PricingDtos.QuoteCalculationResponse;
import com.sreeselvanindustries.pricing.PricingService;
import com.sreeselvanindustries.quotations.QuotationDtos.ApprovalDecisionRequest;
import com.sreeselvanindustries.quotations.QuotationDtos.CreateQuotationItemRequest;
import com.sreeselvanindustries.quotations.QuotationDtos.CreateQuotationRequest;
import com.sreeselvanindustries.quotations.QuotationDtos.CustomerQuotationDecisionRequest;
import com.sreeselvanindustries.quotations.QuotationDtos.QuotationApprovalResponse;
import com.sreeselvanindustries.quotations.QuotationDtos.QuotationItemResponse;
import com.sreeselvanindustries.quotations.QuotationDtos.QuotationResponse;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuotationService {

    private final QuotationRepository quotationRepository;
    private final QuotationItemRepository itemRepository;
    private final QuotationApprovalRepository approvalRepository;
    private final CustomerRepository customerRepository;
    private final AiEnquiryRepository enquiryRepository;
    private final PricingService pricingService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public QuotationService(
            QuotationRepository quotationRepository,
            QuotationItemRepository itemRepository,
            QuotationApprovalRepository approvalRepository,
            CustomerRepository customerRepository,
            AiEnquiryRepository enquiryRepository,
            PricingService pricingService,
            AuditService auditService,
            NotificationService notificationService
    ) {
        this.quotationRepository = quotationRepository;
        this.itemRepository = itemRepository;
        this.approvalRepository = approvalRepository;
        this.customerRepository = customerRepository;
        this.enquiryRepository = enquiryRepository;
        this.pricingService = pricingService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<QuotationResponse> listQuotations(SecurityUserPrincipal principal) {
        List<QuotationEntity> list;
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT")) {
            list = quotationRepository.findAllByOrderByCreatedAtDesc();
        } else {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            list = quotationRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId());
        }
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public QuotationResponse getQuotation(UUID id, SecurityUserPrincipal principal) {
        QuotationEntity entity = findQuotationOrThrow(id);
        enforceAccess(entity, principal);
        return toResponse(entity);
    }

    @Transactional
    public QuotationResponse createQuotation(CreateQuotationRequest req, SecurityUserPrincipal actor) {
        AiEnquiryEntity enquiry = req.enquiryId() != null
                ? enquiryRepository.findById(req.enquiryId()).orElseThrow(() -> new ResourceNotFoundException("Enquiry not found"))
                : null;

        UUID targetCustomerId = req.customerId();
        if (targetCustomerId == null && enquiry != null) {
            targetCustomerId = enquiry.getCustomerId();
        }
        if (targetCustomerId == null && principalIsCustomer(actor)) {
            targetCustomerId = customerRepository.findByUserIdAndDeletedAtIsNull(actor.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"))
                    .getId();
        }
        if (targetCustomerId == null) {
            throw new BusinessRuleException("Customer ID is required to create a quotation");
        }
        CustomerEntity customer = customerRepository.findByIdAndDeletedAtIsNull(targetCustomerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        if (principalIsCustomer(actor) && !customer.getId().equals(targetCustomerId)) {
            throw new AccessDeniedException("Cannot create quotation for another customer");
        }

        QuotationEntity quote = new QuotationEntity();
        quote.setQuotationNumber(CodeGenerator.nextCode("QTN"));
        quote.setEnquiryId(enquiry != null ? enquiry.getId() : null);
        quote.setCustomerId(customer.getId());
        quote.setProjectId(req.projectId() != null ? req.projectId() : (enquiry != null ? enquiry.getProjectId() : null));
        quote.setDeliveryAddressId(enquiry != null ? enquiry.getDeliveryAddressId() : null);
        quote.setVersionNumber(1);
        quote.setStatus(req.submitForApproval() || principalIsCustomer(actor) ? "PENDING_MANAGER_APPROVAL" : "DRAFT");
        quote.setCustomerNotes(req.customerNotes());
        quote.setInternalNotes(req.internalNotes());
        quote.setTermsAndConditions(req.termsAndConditions() != null && !req.termsAndConditions().isBlank()
                ? req.termsAndConditions()
                : "50% advance on order confirmation, balance before dispatch. GST extra at 18%.");
        quote.setCreatedBy(actor.getUserId());
        quote.setValidUntil(LocalDate.now().plusDays(15));

        BigDecimal totalMaterial = BigDecimal.ZERO;
        BigDecimal totalFinishing = BigDecimal.ZERO;
        BigDecimal totalInstall = BigDecimal.ZERO;
        BigDecimal totalWastage = BigDecimal.ZERO;
        BigDecimal totalWeight = BigDecimal.ZERO;
        BigDecimal distKm = req.distanceKm() != null ? req.distanceKm() : new BigDecimal("15");
        boolean hasArea = false;
        boolean hasKg = false;

        QuotationEntity saved = quotationRepository.save(quote);
        List<QuotationItemEntity> savedItems = new ArrayList<>();

        for (CreateQuotationItemRequest itemReq : req.items()) {
            BigDecimal width = itemReq.widthFt() != null ? itemReq.widthFt() : new BigDecimal("4");
            BigDecimal height = itemReq.heightFt() != null ? itemReq.heightFt() : new BigDecimal("4");
            String method = itemReq.pricingMethod() != null && itemReq.pricingMethod().equalsIgnoreCase("MATERIAL_BASED")
                    ? "MATERIAL_BASED"
                    : "AREA_BASED";
            if ("MATERIAL_BASED".equals(method)) hasKg = true; else hasArea = true;

            QuoteCalculationResponse calc = pricingService.calculateDeterministicQuote(new QuoteCalculationRequest(
                    null,
                    width,
                    height,
                    itemReq.quantity(),
                    itemReq.materialPreference(),
                    itemReq.finishSpec(),
                    itemReq.installationRequired(),
                    BigDecimal.ZERO,
                    itemReq.productId(),
                    method,
                    itemReq.estimatedWeightKg()
            ));

            BigDecimal lineMaterial = calc.materialAndFabricationCost();
            BigDecimal lineFinishing = calc.finishingCost();
            BigDecimal lineInstall = calc.installationCost();
            BigDecimal lineWastage = calc.wastageCost();
            BigDecimal lineSubtotal = lineMaterial.add(lineFinishing).add(lineInstall).add(lineWastage);
            BigDecimal unitRate = "MATERIAL_BASED".equals(method) ? calc.ratePerKg() : calc.areaRatePerSqft();

            if (itemReq.customUnitRate() != null && itemReq.customUnitRate().compareTo(BigDecimal.ZERO) > 0) {
                unitRate = itemReq.customUnitRate();
                BigDecimal multiplier = "MATERIAL_BASED".equals(method) ? calc.estimatedWeightKg() : calc.totalAreaSqft();
                lineMaterial = unitRate.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
                lineSubtotal = lineMaterial.add(lineFinishing).add(lineInstall).add(lineWastage);
            }

            QuotationItemEntity item = new QuotationItemEntity();
            item.setQuotationId(saved.getId());
            item.setProductId(itemReq.productId());
            item.setItemName(itemReq.itemName().trim());
            item.setDescription(itemReq.description());
            item.setPricingMethod(method);
            item.setWidthFt(width);
            item.setHeightFt(height);
            item.setAreaSqftPerUnit(calc.areaSqftPerUnit());
            item.setQuantity(itemReq.quantity());
            item.setTotalAreaSqft(calc.totalAreaSqft());
            item.setEstimatedWeightKg(calc.estimatedWeightKg());
            item.setMaterialPreference(itemReq.materialPreference());
            item.setFinishSpec(itemReq.finishSpec());
            item.setInstallationReq(itemReq.installationRequired());
            item.setUnitRate(unitRate);
            item.setMaterialCost(lineMaterial);
            item.setLabourCost(BigDecimal.ZERO);
            item.setFinishingCost(lineFinishing);
            item.setLineTotal(lineSubtotal.setScale(2, RoundingMode.HALF_UP));
            item.setRateSnapshotJson(Map.of(
                    "calculationMode", method,
                    "ratePerSqft", calc.areaRatePerSqft(),
                    "ratePerKg", calc.ratePerKg(),
                    "areaTotal", calc.dualComparisonTotalArea(),
                    "weightTotal", calc.dualComparisonTotalWeight()
            ));
            savedItems.add(itemRepository.save(item));

            totalMaterial = totalMaterial.add(lineMaterial);
            totalFinishing = totalFinishing.add(lineFinishing);
            totalInstall = totalInstall.add(lineInstall);
            totalWastage = totalWastage.add(lineWastage);
            totalWeight = totalWeight.add(calc.estimatedWeightKg());
        }

        BigDecimal transport = distKm.compareTo(BigDecimal.ZERO) > 0
                ? new BigDecimal("600.00").add(distKm.multiply(new BigDecimal("28.00"))).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal subtotal = totalMaterial.add(totalFinishing).add(totalInstall).add(totalWastage).add(transport)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = req.discountAmount() != null ? req.discountAmount().min(subtotal) : BigDecimal.ZERO;
        BigDecimal taxable = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal gstPct = req.gstRatePercent() != null ? req.gstRatePercent() : new BigDecimal("18.00");
        BigDecimal gstAmt = taxable.multiply(gstPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(gstAmt).setScale(2, RoundingMode.HALF_UP);

        saved.setPricingSummaryMode(hasArea && hasKg ? "HYBRID" : (hasKg ? "MATERIAL_BASED" : "AREA_BASED"));
        saved.setMaterialCost(totalMaterial.setScale(2, RoundingMode.HALF_UP));
        saved.setFinishingCost(totalFinishing.setScale(2, RoundingMode.HALF_UP));
        saved.setInstallationCost(totalInstall.setScale(2, RoundingMode.HALF_UP));
        saved.setWastageCost(totalWastage.setScale(2, RoundingMode.HALF_UP));
        saved.setTransportCost(transport);
        saved.setEstimatedTotalWeightKg(totalWeight.setScale(4, RoundingMode.HALF_UP));
        saved.setEstimatedDistanceKm(distKm);
        saved.setSubtotalAmount(subtotal);
        saved.setDiscountAmount(discount);
        saved.setTaxableAmount(taxable);
        saved.setGstRatePercent(gstPct);
        saved.setGstAmount(gstAmt);
        saved.setTotalAmount(total);
        saved.setRateSnapshotJson(Map.of(
                "itemCount", savedItems.size(),
                "summaryMode", saved.getPricingSummaryMode(),
                "gstRatePercent", gstPct
        ));
        saved = quotationRepository.save(saved);

        if (enquiry != null) {
            enquiry.setStatus(EnquiryStatus.QUOTED);
            enquiryRepository.save(enquiry);
        }

        if ("PENDING_MANAGER_APPROVAL".equals(saved.getStatus())) {
            recordApproval(saved, "SUBMITTED", actor.getUserId(), "Submitted for manager review");
            notificationService.notifyRoleStaff(
                    List.of("OWNER", "MANAGER", "ADMIN"),
                    "QUOTATION",
                    "Quotation awaiting approval: " + saved.getQuotationNumber(),
                    "Customer: " + customer.getFullName() + " | Total INR " + saved.getTotalAmount(),
                    "QUOTATION",
                    saved.getId(),
                    "/quotations"
            );
        }

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "QUOTATION_CREATED",
                "QUOTATION",
                saved.getId(),
                null,
                Map.of("quotationNumber", saved.getQuotationNumber(), "totalAmount", saved.getTotalAmount()),
                "Created quotation " + saved.getQuotationNumber()
        );
        return toResponse(saved);
    }

    @Transactional
    public QuotationResponse submitForApproval(UUID id, SecurityUserPrincipal actor) {
        QuotationEntity quote = findQuotationOrThrow(id);
        quote.setStatus("PENDING_MANAGER_APPROVAL");
        QuotationEntity saved = quotationRepository.save(quote);
        recordApproval(saved, "SUBMITTED", actor.getUserId(), "Submitted for manager approval");
        return toResponse(saved);
    }

    @Transactional
    public QuotationResponse approve(UUID id, ApprovalDecisionRequest req, SecurityUserPrincipal actor) {
        QuotationEntity quote = findQuotationOrThrow(id);
        if (req != null && req.overrideDiscountAmount() != null) {
            BigDecimal discount = req.overrideDiscountAmount().min(quote.getSubtotalAmount());
            BigDecimal taxable = quote.getSubtotalAmount().subtract(discount).setScale(2, RoundingMode.HALF_UP);
            BigDecimal gstAmt = taxable.multiply(quote.getGstRatePercent()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            quote.setDiscountAmount(discount);
            quote.setTaxableAmount(taxable);
            quote.setGstAmount(gstAmt);
            quote.setTotalAmount(taxable.add(gstAmt).setScale(2, RoundingMode.HALF_UP));
        }
        quote.setStatus("APPROVED");
        quote.setApprovedBy(actor.getUserId());
        quote.setApprovedAt(Instant.now());
        if (quote.getValidUntil() == null) {
            quote.setValidUntil(LocalDate.now().plusDays(15));
        }
        QuotationEntity saved = quotationRepository.save(quote);
        recordApproval(saved, "APPROVED", actor.getUserId(), req != null ? req.comments() : "Approved");

        customerRepository.findByIdAndDeletedAtIsNull(saved.getCustomerId()).ifPresent(c ->
                notificationService.notifyUser(
                        c.getUserId(),
                        "QUOTATION",
                        "Quotation Approved: " + saved.getQuotationNumber(),
                        "Total INR " + saved.getTotalAmount() + " — ready for your review and confirmation.",
                        "QUOTATION",
                        saved.getId(),
                        "/customer/quotations"
                )
        );
        return toResponse(saved);
    }

    @Transactional
    public QuotationResponse reject(UUID id, ApprovalDecisionRequest req, SecurityUserPrincipal actor) {
        QuotationEntity quote = findQuotationOrThrow(id);
        boolean perm = req != null && req.rejectPermanently();
        quote.setStatus(perm ? "REJECTED_INTERNAL" : "REVISION_REQUIRED");
        QuotationEntity saved = quotationRepository.save(quote);
        recordApproval(saved, perm ? "REJECTED" : "REVISION_REQUIRED", actor.getUserId(), req != null ? req.comments() : "Revision needed");
        return toResponse(saved);
    }

    @Transactional
    public QuotationResponse respondAsCustomer(UUID id, CustomerQuotationDecisionRequest req, SecurityUserPrincipal actor) {
        QuotationEntity quote = findQuotationOrThrow(id);
        enforceAccess(quote, actor);
        String d = req.decision().trim().toUpperCase(Locale.ROOT);
        if (!List.of("ACCEPTED", "CUSTOMER_CHANGE_REQUESTED", "REJECTED_BY_CUSTOMER").contains(d)) {
            throw new BusinessRuleException("Decision must be ACCEPTED, CUSTOMER_CHANGE_REQUESTED, or REJECTED_BY_CUSTOMER");
        }
        if ("ACCEPTED".equals(d) && !"APPROVED".equals(quote.getStatus())) {
            throw new BusinessRuleException("Only approved quotations can be accepted by the customer");
        }
        quote.setStatus(d);
        quote.setCustomerRespondedAt(Instant.now());
        quote.setCustomerFeedback(req.feedback());
        QuotationEntity saved = quotationRepository.save(quote);

        notificationService.notifyRoleStaff(
                List.of("OWNER", "ADMIN", "MANAGER"),
                "QUOTATION",
                "Customer responded to " + saved.getQuotationNumber() + ": " + d,
                req.feedback() != null ? req.feedback() : "Updated quotation status",
                "QUOTATION",
                saved.getId(),
                "/quotations"
        );
        return toResponse(saved);
    }

    private void recordApproval(QuotationEntity quote, String decision, UUID actorId, String comments) {
        QuotationApprovalEntity log = new QuotationApprovalEntity();
        log.setQuotationId(quote.getId());
        log.setVersionNumber(quote.getVersionNumber());
        log.setDecision(decision);
        log.setReviewedBy(actorId);
        log.setComments(comments);
        approvalRepository.save(log);
    }

    private QuotationEntity findQuotationOrThrow(UUID id) {
        return quotationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found"));
    }

    private void enforceAccess(QuotationEntity q, SecurityUserPrincipal principal) {
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "ACCOUNTANT")) {
            return;
        }
        CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
        if (!customer.getId().equals(q.getCustomerId())) {
            throw new AccessDeniedException("You cannot access another customer's quotation");
        }
    }

    private boolean principalIsCustomer(SecurityUserPrincipal principal) {
        return principal.hasRole("CUSTOMER") && !principal.hasAnyRole("OWNER", "ADMIN", "MANAGER");
    }

    private QuotationResponse toResponse(QuotationEntity q) {
        String customerName = customerRepository.findByIdAndDeletedAtIsNull(q.getCustomerId())
                .map(CustomerEntity::getFullName)
                .orElse("Customer");
        List<QuotationItemResponse> items = itemRepository.findByQuotationIdOrderByCreatedAtAsc(q.getId()).stream()
                .map(i -> new QuotationItemResponse(
                        i.getId(), i.getProductId(), i.getItemName(), i.getDescription(), i.getPricingMethod(),
                        i.getWidthFt(), i.getHeightFt(), i.getAreaSqftPerUnit(), i.getQuantity(), i.getTotalAreaSqft(),
                        i.getEstimatedWeightKg(), i.getMaterialPreference(), i.getFinishSpec(), i.isInstallationReq(),
                        i.getUnitRate(), i.getMaterialCost(), i.getFinishingCost(), i.getLineTotal()
                ))
                .toList();
        List<QuotationApprovalResponse> approvals = approvalRepository.findByQuotationIdOrderByDecidedAtDesc(q.getId()).stream()
                .map(a -> new QuotationApprovalResponse(a.getId(), a.getVersionNumber(), a.getDecision(), a.getReviewedBy(), a.getComments(), a.getDecidedAt()))
                .toList();

        return new QuotationResponse(
                q.getId(), q.getQuotationNumber(), q.getEnquiryId(), q.getCustomerId(), customerName, q.getProjectId(),
                q.getVersionNumber(), q.getStatus(), q.getPricingSummaryMode(), q.getMaterialCost(), q.getLabourCost(),
                q.getFinishingCost(), q.getInstallationCost(), q.getWastageCost(), q.getTransportCost(),
                q.getEstimatedTotalWeightKg(), q.getEstimatedDistanceKm(), q.getSubtotalAmount(), q.getDiscountAmount(),
                q.getTaxableAmount(), q.getGstRatePercent(), q.getGstAmount(), q.getTotalAmount(), q.getValidUntil(),
                q.getTermsAndConditions(), q.getCustomerNotes(), q.getInternalNotes(), q.getCustomerFeedback(),
                q.getApprovedAt(), q.getCustomerRespondedAt(), q.getCreatedAt(), items, approvals
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
