package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.auth.AuthDtos.AuthResponse;
import com.sreeselvanindustries.auth.AuthDtos.RegisterCustomerRequest;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.customers.AddressType;
import com.sreeselvanindustries.customers.CustomerAddressEntity;
import com.sreeselvanindustries.customers.CustomerAddressRepository;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.customers.CustomerType;
import com.sreeselvanindustries.forms.FormSubmissionDocument;
import com.sreeselvanindustries.forms.FormSubmissionMongoService;
import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.RoleRepository;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import com.sreeselvanindustries.users.UserType;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerRegistrationService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final CustomerRepository customers;
    private final CustomerAddressRepository addresses;
    private final PasswordEncoder encoder;
    private final AuthSessionService sessions;
    private final AuditService audit;
    private final FormSubmissionMongoService formMongoService;

    public CustomerRegistrationService(
            UserRepository users,
            RoleRepository roles,
            CustomerRepository customers,
            CustomerAddressRepository addresses,
            PasswordEncoder encoder,
            AuthSessionService sessions,
            AuditService audit,
            FormSubmissionMongoService formMongoService
    ) {
        this.users = users;
        this.roles = roles;
        this.customers = customers;
        this.addresses = addresses;
        this.encoder = encoder;
        this.sessions = sessions;
        this.audit = audit;
        this.formMongoService = formMongoService;
    }

    @Transactional
    public AuthResponse register(RegisterCustomerRequest req, String deviceInfo) {
        if (req.customerType() == CustomerType.BUSINESS && isBlank(req.businessName())) {
            throw new BusinessRuleException("Business name is required for business customer accounts.");
        }
        String phone = PhoneNormalizer.normalize(req.phone());
        String email = !isBlank(req.email()) ? req.email().trim().toLowerCase() : null;
        if (users.existsByPhone(phone) || (email != null && users.existsByEmailIgnoreCase(email))) {
            throw new ConflictException("Mobile number or email is already registered.");
        }

        RoleEntity role = roles.findByCode("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role missing."));

        String encodedPassword = encoder.encode(req.password());
        UserEntity savedUser = users.save(UserEntity.newActiveAccount(
                req.fullName().trim(),
                phone,
                email,
                encodedPassword,
                UserType.CUSTOMER,
                role
        ));

        CustomerEntity savedCustomer = customers.save(CustomerEntity.registeredProfile(
                savedUser.getId(),
                CodeGenerator.nextCode("SSI-CUST"),
                req.customerType(),
                req.fullName().trim(),
                trimOrNull(req.businessName()),
                trimOrNull(req.customerCategory()),
                phone,
                email,
                !isBlank(req.gstNumber()) ? req.gstNumber().trim().toUpperCase() : null,
                !isBlank(req.panNumber()) ? req.panNumber().trim().toUpperCase() : null
        ));

        savePrimaryAddressIfPresent(savedCustomer, phone, req);
        audit.record(savedUser.getId(), "CUSTOMER", "REGISTER_CUSTOMER", "customers", savedCustomer.getId(),
                null, Map.of("customerCode", savedCustomer.getCustomerCode()), "Customer registered");

        recordSignupForm(req, savedUser, savedCustomer, encodedPassword);
        return sessions.issueSessionTokens(savedUser.getId(), deviceInfo);
    }

    private void recordSignupForm(
            RegisterCustomerRequest req,
            UserEntity savedUser,
            CustomerEntity savedCustomer,
            String encodedPassword
    ) {
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("customerType", savedCustomer.getCustomerType().name());
        formData.put("fullName", savedCustomer.getFullName());
        formData.put("phone", savedCustomer.getPhone());
        if (savedCustomer.getEmail() != null) formData.put("email", savedCustomer.getEmail());
        if (savedCustomer.getBusinessName() != null) formData.put("businessName", savedCustomer.getBusinessName());
        if (savedCustomer.getGstNumber() != null) formData.put("gstNumber", savedCustomer.getGstNumber());
        if (!isBlank(req.addressLine1())) formData.put("addressLine1", req.addressLine1().trim());
        if (!isBlank(req.city())) formData.put("city", req.city().trim());
        if (!isBlank(req.state())) formData.put("state", req.state().trim());
        if (!isBlank(req.postalCode())) formData.put("postalCode", req.postalCode().trim());
        formData.put("customerCode", savedCustomer.getCustomerCode());
        formData.put("passwordProvided", true);

        FormSubmissionDocument doc = new FormSubmissionDocument();
        doc.setCategory("CUSTOMER");
        doc.setFormType("CUSTOMER_SIGNUP");
        doc.setAction("SIGNUP");
        doc.setSourceForm("Portal Customer Sign Up Form");
        doc.setStatus("SUCCESS");
        doc.setFullName(savedCustomer.getFullName());
        doc.setIdentifier(savedCustomer.getEmail() != null ? savedCustomer.getEmail() : savedCustomer.getPhone());
        doc.setPhone(savedCustomer.getPhone());
        doc.setEmail(savedCustomer.getEmail());
        doc.setCustomerType(savedCustomer.getCustomerType().name());
        doc.setBusinessName(savedCustomer.getBusinessName());
        doc.setCustomerCode(savedCustomer.getCustomerCode());
        doc.setRoles(Set.of("CUSTOMER"));
        doc.setUserId(savedUser.getId());
        doc.setCustomerId(savedCustomer.getId());
        doc.setPasswordHash(encodedPassword);
        doc.setFormData(formData);
        formMongoService.record(doc);
    }

    private void savePrimaryAddressIfPresent(CustomerEntity customer, String phone, RegisterCustomerRequest req) {
        if (isBlank(req.addressLine1()) || isBlank(req.city()) || isBlank(req.postalCode())) {
            return;
        }
        CustomerAddressEntity addr = new CustomerAddressEntity();
        addr.setCustomerId(customer.getId());
        addr.setLabel("Primary Address");
        addr.setAddressType(AddressType.BOTH);
        addr.setContactName(customer.getFullName());
        addr.setContactPhone(phone);
        addr.setLine1(req.addressLine1().trim());
        addr.setCity(req.city().trim());
        addr.setState(!isBlank(req.state()) ? req.state().trim() : "Tamil Nadu");
        addr.setPostalCode(req.postalCode().trim());
        addr.setDefault(true);
        addresses.save(addr);
    }

    private static boolean isBlank(String val) {
        return val == null || val.isBlank();
    }

    private static String trimOrNull(String val) {
        return !isBlank(val) ? val.trim() : null;
    }
}
