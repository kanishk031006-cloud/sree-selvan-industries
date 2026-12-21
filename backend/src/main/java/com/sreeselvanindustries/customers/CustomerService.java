package com.sreeselvanindustries.customers;

import com.sreeselvanindustries.aiquotation.AiEnquiryEntity;
import com.sreeselvanindustries.aiquotation.AiEnquiryMessageEntity;
import com.sreeselvanindustries.aiquotation.AiEnquiryMessageRepository;
import com.sreeselvanindustries.aiquotation.AiEnquiryRepository;
import com.sreeselvanindustries.aiquotation.EnquiryChannel;
import com.sreeselvanindustries.aiquotation.EnquirySenderRole;
import com.sreeselvanindustries.aiquotation.EnquiryStatus;
import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerDtos.CreateAddressRequest;
import com.sreeselvanindustries.customers.CustomerDtos.CreateCustomerNoteRequest;
import com.sreeselvanindustries.customers.CustomerDtos.CreateCustomerRequest;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerAddressResponse;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerDetailResponse;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerNoteResponse;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerSummaryResponse;
import com.sreeselvanindustries.customers.CustomerDtos.GuestEnquiryRequest;
import com.sreeselvanindustries.customers.CustomerDtos.GuestEnquiryResponse;
import com.sreeselvanindustries.customers.CustomerDtos.UpdateCustomerRequest;
import com.sreeselvanindustries.forms.FormSubmissionDocument;
import com.sreeselvanindustries.forms.FormSubmissionMongoService;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final CustomerNoteRepository noteRepository;
    private final AiEnquiryRepository enquiryRepository;
    private final AiEnquiryMessageRepository enquiryMessageRepository;
    private final AuditService auditService;
    private final FormSubmissionMongoService formMongoService;

    public CustomerService(
            CustomerRepository customerRepository,
            CustomerAddressRepository addressRepository,
            CustomerNoteRepository noteRepository,
            AiEnquiryRepository enquiryRepository,
            AiEnquiryMessageRepository enquiryMessageRepository,
            AuditService auditService,
            FormSubmissionMongoService formMongoService
    ) {
        this.customerRepository = customerRepository;
        this.addressRepository = addressRepository;
        this.noteRepository = noteRepository;
        this.enquiryRepository = enquiryRepository;
        this.enquiryMessageRepository = enquiryMessageRepository;
        this.auditService = auditService;
        this.formMongoService = formMongoService;
    }

    @Transactional
    public GuestEnquiryResponse submitGuestEnquiry(GuestEnquiryRequest req) {
        String normalizedPhone = PhoneNormalizer.normalize(req.phone());
        CustomerEntity customer = customerRepository
                .findFirstByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNullOrderByCreatedAtDesc(normalizedPhone)
                .orElseGet(() -> {
                    CustomerEntity guest = new CustomerEntity();
                    guest.setCustomerCode(CodeGenerator.nextCode("GST"));
                    guest.setCustomerType(req.customerType() != null ? req.customerType() : CustomerType.INDIVIDUAL);
                    guest.setGuest(true);
                    guest.setFullName(req.fullName().trim());
                    guest.setBusinessName(blankToNull(req.businessName()));
                    guest.setPhone(normalizedPhone);
                    guest.setEmail(blankToNullLower(req.email()));
                    return customerRepository.save(guest);
                });

        AiEnquiryEntity enquiry = new AiEnquiryEntity();
        enquiry.setEnquiryNumber(CodeGenerator.nextCode("ENQ"));
        enquiry.setCustomerId(customer.getId());
        enquiry.setSourceChannel(EnquiryChannel.WEB_FORM);
        enquiry.setStatus(EnquiryStatus.COLLECTING_REQUIREMENTS);
        enquiry.setProductCategoryName(blankToNull(req.productCategoryName()));
        enquiry.setMaterialPreference(blankToNull(req.materialPreference()));
        enquiry.setDeliveryLocationText(blankToNull(req.deliveryLocationText()));
        AiEnquiryEntity savedEnquiry = enquiryRepository.save(enquiry);

        AiEnquiryMessageEntity msg = new AiEnquiryMessageEntity();
        msg.setEnquiryId(savedEnquiry.getId());
        msg.setSenderRole(EnquirySenderRole.CUSTOMER);
        msg.setMessageText(req.requirementMessage().trim());
        enquiryMessageRepository.save(msg);

        auditService.record(
                null,
                "GUEST",
                "GUEST_ENQUIRY_SUBMITTED",
                "AI_ENQUIRY",
                savedEnquiry.getId(),
                null,
                Map.of("enquiryNumber", savedEnquiry.getEnquiryNumber(), "customerCode", customer.getCustomerCode()),
                "Guest enquiry submitted for " + customer.getFullName()
        );

        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("fullName", customer.getFullName());
        formData.put("phone", customer.getPhone());
        if (customer.getEmail() != null) formData.put("email", customer.getEmail());
        formData.put("customerType", customer.getCustomerType().name());
        if (customer.getBusinessName() != null) formData.put("businessName", customer.getBusinessName());
        if (savedEnquiry.getProductCategoryName() != null) {
            formData.put("productCategoryName", savedEnquiry.getProductCategoryName());
        }
        if (savedEnquiry.getDeliveryLocationText() != null) {
            formData.put("deliveryLocationText", savedEnquiry.getDeliveryLocationText());
        }
        formData.put("requirementMessage", req.requirementMessage().trim());
        formData.put("enquiryNumber", savedEnquiry.getEnquiryNumber());
        formData.put("customerCode", customer.getCustomerCode());

        FormSubmissionDocument doc = new FormSubmissionDocument();
        doc.setCategory("CUSTOMER");
        doc.setFormType("CUSTOMER_GUEST_ENQUIRY");
        doc.setAction("ENQUIRY");
        doc.setSourceForm("Public Guest Enquiry Form");
        doc.setStatus("SUCCESS");
        doc.setFullName(customer.getFullName());
        doc.setIdentifier(customer.getPhone());
        doc.setPhone(customer.getPhone());
        doc.setEmail(customer.getEmail());
        doc.setCustomerType(customer.getCustomerType().name());
        doc.setBusinessName(customer.getBusinessName());
        doc.setCustomerCode(customer.getCustomerCode());
        doc.setCustomerId(customer.getId());
        doc.setRoles(Set.of("GUEST"));
        doc.setFormData(formData);
        formMongoService.record(doc);

        return new GuestEnquiryResponse(
                customer.getId(),
                customer.getCustomerCode(),
                savedEnquiry.getId(),
                savedEnquiry.getEnquiryNumber(),
                savedEnquiry.getStatus().name()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerSummaryResponse> listCustomers(
            CustomerType customerType,
            Boolean isGuest,
            Boolean isActive,
            String search,
            int page,
            int size
    ) {
        String normalizedSearch = search != null && !search.isBlank() ? search.trim() : null;
        Page<CustomerEntity> result = customerRepository.searchCustomers(
                customerType,
                isGuest,
                isActive,
                normalizedSearch,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(result.map(this::toSummary));
    }

    @Transactional(readOnly = true)
    public CustomerDetailResponse getMyCustomerProfile(SecurityUserPrincipal principal) {
        CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for current user"));
        return buildDetail(customer, false);
    }

    @Transactional(readOnly = true)
    public CustomerDetailResponse getCustomerDetail(UUID customerId, SecurityUserPrincipal principal) {
        CustomerEntity customer = findActiveCustomer(customerId);
        enforceCustomerReadAccess(customer, principal);
        boolean includeNotes = isInternalStaff(principal);
        return buildDetail(customer, includeNotes);
    }

    @Transactional
    public CustomerSummaryResponse createCustomer(CreateCustomerRequest req, SecurityUserPrincipal actor) {
        String normalizedPhone = PhoneNormalizer.normalize(req.phone());
        CustomerEntity customer = new CustomerEntity();
        customer.setCustomerCode(CodeGenerator.nextCode("CUS"));
        customer.setCustomerType(req.customerType());
        customer.setGuest(false);
        customer.setFullName(req.fullName().trim());
        customer.setBusinessName(blankToNull(req.businessName()));
        customer.setCustomerCategory(blankToNull(req.customerCategory()));
        customer.setPhone(normalizedPhone);
        customer.setAlternatePhone(PhoneNormalizer.normalize(blankToNull(req.alternatePhone())));
        customer.setEmail(blankToNullLower(req.email()));
        customer.setGstNumber(blankToNullUpper(req.gstNumber()));
        customer.setPanNumber(blankToNullUpper(req.panNumber()));
        customer.setNotes(blankToNull(req.notes()));

        CustomerEntity saved = customerRepository.save(customer);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "CUSTOMER_CREATED",
                "CUSTOMER",
                saved.getId(),
                null,
                Map.of("customerCode", saved.getCustomerCode(), "type", saved.getCustomerType().name()),
                "Created customer profile " + saved.getFullName()
        );

        recordCustomerForm("CREATE", "Admin Customer CRM Form", saved);
        return toSummary(saved);
    }

    @Transactional
    public CustomerSummaryResponse updateCustomer(
            UUID customerId,
            UpdateCustomerRequest req,
            SecurityUserPrincipal actor
    ) {
        CustomerEntity customer = findActiveCustomer(customerId);
        enforceCustomerReadAccess(customer, actor);

        customer.setFullName(req.fullName().trim());
        customer.setBusinessName(blankToNull(req.businessName()));
        customer.setCustomerCategory(blankToNull(req.customerCategory()));
        customer.setAlternatePhone(PhoneNormalizer.normalize(blankToNull(req.alternatePhone())));
        customer.setEmail(blankToNullLower(req.email()));
        customer.setGstNumber(blankToNullUpper(req.gstNumber()));
        customer.setPanNumber(blankToNullUpper(req.panNumber()));
        if (isInternalStaff(actor)) {
            if (req.hasCustomPricing() != null) {
                customer.setHasCustomPricing(req.hasCustomPricing());
            }
            customer.setNotes(blankToNull(req.notes()));
        }

        CustomerEntity saved = customerRepository.save(customer);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "CUSTOMER_UPDATED",
                "CUSTOMER",
                saved.getId(),
                null,
                Map.of("customerCode", saved.getCustomerCode()),
                "Updated customer profile " + saved.getFullName()
        );

        recordCustomerForm("UPDATE", "Customer Profile Form", saved);
        return toSummary(saved);
    }

    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> listAddresses(UUID customerId, SecurityUserPrincipal actor) {
        CustomerEntity customer = findActiveCustomer(customerId);
        enforceCustomerReadAccess(customer, actor);
        return addressRepository.findByCustomerIdAndIsActiveTrueOrderByIsDefaultDescCreatedAtAsc(customerId)
                .stream()
                .map(this::toAddressResponse)
                .toList();
    }

    @Transactional
    public CustomerAddressResponse addAddress(
            UUID customerId,
            CreateAddressRequest req,
            SecurityUserPrincipal actor
    ) {
        CustomerEntity customer = findActiveCustomer(customerId);
        enforceCustomerReadAccess(customer, actor);

        if (req.isDefault()) {
            addressRepository.findByCustomerIdAndIsActiveTrueOrderByIsDefaultDescCreatedAtAsc(customerId)
                    .forEach(existing -> {
                        if (existing.isDefault()) {
                            existing.setDefault(false);
                            addressRepository.save(existing);
                        }
                    });
        }

        CustomerAddressEntity addr = new CustomerAddressEntity();
        addr.setCustomerId(customerId);
        addr.setLabel(req.label().trim());
        addr.setAddressType(req.addressType());
        addr.setContactName(blankToNull(req.contactName()));
        addr.setContactPhone(PhoneNormalizer.normalize(blankToNull(req.contactPhone())));
        addr.setLine1(req.line1().trim());
        addr.setLine2(blankToNull(req.line2()));
        addr.setLandmark(blankToNull(req.landmark()));
        addr.setCity(req.city().trim());
        addr.setDistrict(blankToNull(req.district()));
        addr.setState(req.state() != null && !req.state().isBlank() ? req.state().trim() : "Tamil Nadu");
        addr.setPostalCode(req.postalCode().trim());
        addr.setDefault(req.isDefault());
        addr.setActive(true);

        return toAddressResponse(addressRepository.save(addr));
    }

    @Transactional
    public void deactivateAddress(UUID customerId, UUID addressId, SecurityUserPrincipal actor) {
        CustomerEntity customer = findActiveCustomer(customerId);
        enforceCustomerReadAccess(customer, actor);
        CustomerAddressEntity addr = addressRepository.findByIdAndCustomerIdAndIsActiveTrue(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        addr.setActive(false);
        addr.setDefault(false);
        addressRepository.save(addr);
    }

    @Transactional(readOnly = true)
    public List<CustomerNoteResponse> listNotes(UUID customerId) {
        findActiveCustomer(customerId);
        return noteRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toNoteResponse)
                .toList();
    }

    @Transactional
    public CustomerNoteResponse addNote(UUID customerId, CreateCustomerNoteRequest req, SecurityUserPrincipal actor) {
        findActiveCustomer(customerId);
        CustomerNoteEntity note = new CustomerNoteEntity();
        note.setCustomerId(customerId);
        note.setNoteType(req.noteType());
        note.setSubject(blankToNull(req.subject()));
        note.setContent(req.content().trim());
        note.setCreatedBy(actor.getUserId());
        return toNoteResponse(noteRepository.save(note));
    }

    private void recordCustomerForm(String action, String sourceForm, CustomerEntity c) {
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("customerCode", c.getCustomerCode());
        formData.put("customerType", c.getCustomerType().name());
        formData.put("fullName", c.getFullName());
        formData.put("phone", c.getPhone());
        if (c.getEmail() != null) formData.put("email", c.getEmail());
        if (c.getBusinessName() != null) formData.put("businessName", c.getBusinessName());
        if (c.getGstNumber() != null) formData.put("gstNumber", c.getGstNumber());
        if (c.getNotes() != null) formData.put("notes", c.getNotes());

        FormSubmissionDocument doc = new FormSubmissionDocument();
        doc.setCategory("CUSTOMER");
        doc.setFormType("CUSTOMER_FORM");
        doc.setAction(action);
        doc.setSourceForm(sourceForm);
        doc.setStatus("SUCCESS");
        doc.setFullName(c.getFullName());
        doc.setIdentifier(c.getCustomerCode());
        doc.setPhone(c.getPhone());
        doc.setEmail(c.getEmail());
        doc.setCustomerType(c.getCustomerType().name());
        doc.setBusinessName(c.getBusinessName());
        doc.setCustomerCode(c.getCustomerCode());
        doc.setCustomerId(c.getId());
        doc.setUserId(c.getUserId());
        doc.setRoles(Set.of("CUSTOMER"));
        doc.setFormData(formData);
        formMongoService.record(doc);
    }

    private CustomerEntity findActiveCustomer(UUID customerId) {
        return customerRepository.findByIdAndDeletedAtIsNull(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }

    private void enforceCustomerReadAccess(CustomerEntity customer, SecurityUserPrincipal principal) {
        if (isInternalStaff(principal)) {
            return;
        }
        if (customer.getUserId() == null || !customer.getUserId().equals(principal.getUserId())) {
            throw new BusinessRuleException("You do not have access to this customer profile");
        }
    }

    private static boolean isInternalStaff(SecurityUserPrincipal principal) {
        return principal.getRoleCodes().stream().anyMatch(r -> !"CUSTOMER".equals(r));
    }

    private CustomerDetailResponse buildDetail(CustomerEntity customer, boolean includeNotes) {
        List<CustomerAddressResponse> addresses = addressRepository
                .findByCustomerIdAndIsActiveTrueOrderByIsDefaultDescCreatedAtAsc(customer.getId())
                .stream()
                .map(this::toAddressResponse)
                .toList();
        List<CustomerNoteResponse> notes = includeNotes
                ? noteRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream()
                        .map(this::toNoteResponse)
                        .toList()
                : List.of();
        return new CustomerDetailResponse(toSummary(customer), addresses, notes);
    }

    private CustomerSummaryResponse toSummary(CustomerEntity c) {
        return new CustomerSummaryResponse(
                c.getId(),
                c.getUserId(),
                c.getCustomerCode(),
                c.getCustomerType(),
                c.isGuest(),
                c.getFullName(),
                c.getBusinessName(),
                c.getCustomerCategory(),
                c.getEmail(),
                c.getPhone(),
                c.getAlternatePhone(),
                c.getGstNumber(),
                c.getPanNumber(),
                c.isHasCustomPricing(),
                c.getOutstandingBalance(),
                c.isActive(),
                c.getCreatedAt()
        );
    }

    private CustomerAddressResponse toAddressResponse(CustomerAddressEntity a) {
        return new CustomerAddressResponse(
                a.getId(),
                a.getCustomerId(),
                a.getLabel(),
                a.getAddressType(),
                a.getContactName(),
                a.getContactPhone(),
                a.getLine1(),
                a.getLine2(),
                a.getLandmark(),
                a.getCity(),
                a.getDistrict(),
                a.getState(),
                a.getPostalCode(),
                a.getCountry(),
                a.isDefault()
        );
    }

    private CustomerNoteResponse toNoteResponse(CustomerNoteEntity n) {
        return new CustomerNoteResponse(
                n.getId(),
                n.getCustomerId(),
                n.getNoteType(),
                n.getSubject(),
                n.getContent(),
                n.getCreatedBy(),
                n.getCreatedAt()
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }

    private static String blankToNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }

    private static String blankToNullLower(String value) {
        return value != null && !value.isBlank() ? value.trim().toLowerCase() : null;
    }

    private static String blankToNullUpper(String value) {
        return value != null && !value.isBlank() ? value.trim().toUpperCase() : null;
    }
}
