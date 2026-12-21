package com.sreeselvanindustries.system;

import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.customers.CustomerType;
import com.sreeselvanindustries.employees.EmployeeEntity;
import com.sreeselvanindustries.employees.EmployeeRepository;
import com.sreeselvanindustries.forms.FormSubmissionDocument;
import com.sreeselvanindustries.forms.FormSubmissionMongoService;
import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.RoleRepository;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import com.sreeselvanindustries.users.UserStatus;
import com.sreeselvanindustries.users.UserType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds official roles and company settings when running under the 'preview' profile
 * (in-memory H2) and restores any previously registered MongoDB user accounts.
 */
@Component
@Profile("preview")
@Order(10)
public class PreviewDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PreviewDataInitializer.class);

    private final RoleRepository roleRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final FormSubmissionMongoService formMongoService;

    public PreviewDataInitializer(
            RoleRepository roleRepository,
            SystemSettingRepository systemSettingRepository,
            UserRepository userRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            FormSubmissionMongoService formMongoService
    ) {
        this.roleRepository = roleRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.formMongoService = formMongoService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedRoles();
        seedSettings();
        restoreMongoAccounts();
    }

    private void seedRoles() {
        List<RoleSeed> roles = List.of(
                new RoleSeed("OWNER", "Owner", "Complete business visibility, pricing, financial reports, and system administration"),
                new RoleSeed("ADMIN", "Admin", "Operations administration across customers, products, inventory, quotations, orders, and deliveries"),
                new RoleSeed("MANAGER", "Manager", "Quotation review & approval, order confirmation, production supervision, and employee assignment"),
                new RoleSeed("ACCOUNTANT", "Accountant", "Invoices, cash receipts, online payment reconciliation, and GST/financial reporting"),
                new RoleSeed("STOREKEEPER", "Storekeeper", "Materials catalog, stock receipts, stock issues, and purchase records"),
                new RoleSeed("PRODUCTION_SUPERVISOR", "Production Supervisor", "Work order execution, task assignment, progress review, and quality inspection"),
                new RoleSeed("EMPLOYEE", "Employee", "Assigned production work orders, progress updates, and workshop photo/video uploads"),
                new RoleSeed("CUSTOMER", "Customer", "Personal/business profile, projects, enquiries, quotations, orders, invoices, and deliveries")
        );

        for (RoleSeed seed : roles) {
            if (roleRepository.findByCode(seed.code()).isEmpty()) {
                RoleEntity role = new RoleEntity();
                role.setCode(seed.code());
                role.setName(seed.name());
                role.setDescription(seed.description());
                role.setSystem(true);
                roleRepository.save(role);
            }
        }
    }

    private void seedSettings() {
        List<SettingSeed> settings = List.of(
                new SettingSeed("company.name", "Sree Selvan Industries", "STRING", "BRANDING", "Official registered business name", true),
                new SettingSeed("company.tagline", "Smart Steel Fabrication & Business Management", "STRING", "BRANDING", "Official application tagline", true),
                new SettingSeed("company.address", "324, Nasiyanur Road, Narayanavalasu, Erode, Tamil Nadu 638011, India.", "STRING", "BRANDING", "Registered workshop & dispatch address", true),
                new SettingSeed("company.currency", "INR", "STRING", "FINANCE", "Primary business currency code", true),
                new SettingSeed("tax.default_gst_percent", "18.00", "NUMBER", "FINANCE", "Default configurable GST percentage", false),
                new SettingSeed("quotation.default_validity_days", "15", "NUMBER", "QUOTATION", "Default quotation validity days", false),
                new SettingSeed("ui.sample_data_notice_enabled", "true", "BOOLEAN", "SYSTEM", "Show explicit sample-data notice", true)
        );

        for (SettingSeed seed : settings) {
            if (systemSettingRepository.findBySettingKey(seed.key()).isEmpty()) {
                SystemSetting setting = new SystemSetting();
                setting.setSettingKey(seed.key());
                setting.setSettingValue(seed.value());
                setting.setValueType(seed.valueType());
                setting.setCategory(seed.category());
                setting.setDescription(seed.description());
                setting.setPublic(seed.isPublic());
                systemSettingRepository.save(setting);
            }
        }
    }

    private void restoreMongoAccounts() {
        List<FormSubmissionDocument> seeds = formMongoService.listAccountSeeds();
        if (seeds.isEmpty()) {
            return;
        }
        int restored = 0;
        for (FormSubmissionDocument doc : seeds) {
            try {
                if (doc.getPhone() == null || doc.getPhone().isBlank()
                        || doc.getPasswordHash() == null || doc.getPasswordHash().isBlank()) {
                    continue;
                }
                String phone = doc.getPhone().trim();
                String email = doc.getEmail() != null && !doc.getEmail().isBlank()
                        ? doc.getEmail().trim().toLowerCase()
                        : null;
                if (userRepository.existsByPhone(phone) || (email != null && userRepository.existsByEmailIgnoreCase(email))) {
                    continue;
                }

                boolean isCustomer = "CUSTOMER".equalsIgnoreCase(doc.getCategory());
                Set<String> roleCodes = doc.getRoles() != null && !doc.getRoles().isEmpty()
                        ? doc.getRoles()
                        : Set.of(isCustomer ? "CUSTOMER" : "EMPLOYEE");

                Set<RoleEntity> resolvedRoles = new HashSet<>();
                for (String code : roleCodes) {
                    roleRepository.findByCode(code).ifPresent(resolvedRoles::add);
                }
                if (resolvedRoles.isEmpty()) {
                    continue;
                }

                UserEntity user = new UserEntity();
                user.setFullName(doc.getFullName() != null && !doc.getFullName().isBlank() ? doc.getFullName() : phone);
                user.setPhone(phone);
                user.setEmail(email);
                user.setPasswordHash(doc.getPasswordHash());
                user.setUserType(isCustomer ? UserType.CUSTOMER : UserType.INTERNAL);
                user.setStatus(UserStatus.ACTIVE);
                user.setActive(true);
                user.setRoles(resolvedRoles);
                UserEntity savedUser = userRepository.save(user);

                if (isCustomer) {
                    CustomerType custType = CustomerType.INDIVIDUAL;
                    if ("BUSINESS".equalsIgnoreCase(doc.getCustomerType())) {
                        custType = CustomerType.BUSINESS;
                    }
                    String custCode = doc.getCustomerCode() != null && !doc.getCustomerCode().isBlank()
                            ? doc.getCustomerCode()
                            : "SSI-CUST-" + savedUser.getId().toString().substring(0, 8).toUpperCase();
                    customerRepository.save(CustomerEntity.registeredProfile(
                            savedUser.getId(),
                            custCode,
                            custType,
                            savedUser.getFullName(),
                            doc.getBusinessName(),
                            null,
                            phone,
                            email,
                            null,
                            null
                    ));
                } else if (doc.getEmployeeCode() != null
                        || "EMPLOYEE_SIGNUP".equals(doc.getFormType())
                        || "OWNER_BOOTSTRAP".equals(doc.getFormType())) {
                    String empCode = doc.getEmployeeCode() != null
                            && !doc.getEmployeeCode().isBlank()
                            && employeeRepository.findByEmployeeCodeIgnoreCaseAndDeletedAtIsNull(doc.getEmployeeCode()).isEmpty()
                            ? doc.getEmployeeCode()
                            : "EMP-" + savedUser.getId().toString().substring(0, 8).toUpperCase();
                    EmployeeEntity employee = new EmployeeEntity();
                    employee.setUserId(savedUser.getId());
                    employee.setEmployeeCode(empCode);
                    employee.setDesignation(doc.getDesignation() != null && !doc.getDesignation().isBlank()
                            ? doc.getDesignation()
                            : "Fabrication Staff");
                    employee.setDepartment(doc.getDepartment() != null && !doc.getDepartment().isBlank()
                            ? doc.getDepartment()
                            : "Workshop");
                    employee.setSkillSet(doc.getSkillSet());
                    employee.setJoiningDate(LocalDate.now());
                    employee.setDailyWageRate(BigDecimal.ZERO);
                    employee.setAvailable(true);
                    employee.setActive(true);
                    employeeRepository.save(employee);
                }
                restored++;
            } catch (Exception ex) {
                log.debug("Skipped restoring MongoDB account seed {}: {}", doc.getId(), ex.getMessage());
            }
        }
        if (restored > 0) {
            log.info("Restored {} user account(s) from MongoDB steal.form into preview session.", restored);
        }
    }

    private record RoleSeed(String code, String name, String description) {}

    private record SettingSeed(
            String key,
            String value,
            String valueType,
            String category,
            String description,
            boolean isPublic
    ) {}
}
