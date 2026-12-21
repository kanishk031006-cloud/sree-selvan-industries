package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.auth.AuthDtos.AuthResponse;
import com.sreeselvanindustries.auth.AuthDtos.BootstrapOwnerRequest;
import com.sreeselvanindustries.auth.AuthDtos.BootstrapStatusResponse;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.PhoneNormalizer;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerBootstrapService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final EmployeeRepository employees;
    private final PasswordEncoder encoder;
    private final AuthSessionService sessions;
    private final AuditService audit;
    private final FormSubmissionMongoService formMongoService;

    public OwnerBootstrapService(
            UserRepository users,
            RoleRepository roles,
            EmployeeRepository employees,
            PasswordEncoder encoder,
            AuthSessionService sessions,
            AuditService audit,
            FormSubmissionMongoService formMongoService
    ) {
        this.users = users;
        this.roles = roles;
        this.employees = employees;
        this.encoder = encoder;
        this.sessions = sessions;
        this.audit = audit;
        this.formMongoService = formMongoService;
    }

    @Transactional(readOnly = true)
    public BootstrapStatusResponse status() {
        return new BootstrapStatusResponse(users.existsAnyUserWithRole("OWNER"));
    }

    @Transactional
    public AuthResponse createInitialOwner(BootstrapOwnerRequest req, String deviceInfo) {
        if (users.existsAnyUserWithRole("OWNER")) {
            throw new ConflictException("Initial owner setup is already complete.");
        }
        String phone = PhoneNormalizer.normalize(req.phone());
        String email = req.email().trim().toLowerCase();
        if (users.existsByPhone(phone) || users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email or mobile number is already registered.");
        }

        RoleEntity ownerRole = roles.findByCode("OWNER")
                .orElseThrow(() -> new IllegalStateException("OWNER role missing."));

        String encodedPassword = encoder.encode(req.password());
        UserEntity user = new UserEntity();
        user.setFullName(req.fullName().trim());
        user.setPhone(phone);
        user.setEmail(email);
        user.setPasswordHash(encodedPassword);
        user.setUserType(UserType.INTERNAL);
        user.setStatus(UserStatus.ACTIVE);
        user.setActive(true);
        user.setLastLoginAt(Instant.now());
        user.getRoles().add(ownerRole);
        user = users.save(user);

        EmployeeEntity profile = new EmployeeEntity();
        profile.setUserId(user.getId());
        profile.setEmployeeCode(CodeGenerator.nextCode("SSI-EMP"));
        profile.setDesignation("Owner & Managing Director");
        profile.setDepartment("Management");
        profile.setJoiningDate(LocalDate.now());
        profile.setDailyWageRate(BigDecimal.ZERO);
        EmployeeEntity savedProfile = employees.save(profile);

        audit.record(user.getId(), "OWNER", "BOOTSTRAP_OWNER", "users", user.getId(),
                null, Map.of("email", email), "Initial owner account created");

        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("fullName", user.getFullName());
        formData.put("phone", phone);
        formData.put("email", email);
        formData.put("employeeCode", savedProfile.getEmployeeCode());
        formData.put("designation", savedProfile.getDesignation());
        formData.put("department", savedProfile.getDepartment());
        formData.put("passwordProvided", true);

        FormSubmissionDocument doc = new FormSubmissionDocument();
        doc.setCategory("EMPLOYEE");
        doc.setFormType("OWNER_BOOTSTRAP");
        doc.setAction("SIGNUP");
        doc.setSourceForm("Initial Owner Setup Form");
        doc.setStatus("SUCCESS");
        doc.setFullName(user.getFullName());
        doc.setIdentifier(email);
        doc.setPhone(phone);
        doc.setEmail(email);
        doc.setEmployeeCode(savedProfile.getEmployeeCode());
        doc.setDesignation(savedProfile.getDesignation());
        doc.setDepartment(savedProfile.getDepartment());
        doc.setRoles(Set.of("OWNER"));
        doc.setUserId(user.getId());
        doc.setEmployeeId(savedProfile.getId());
        doc.setPasswordHash(encodedPassword);
        doc.setFormData(formData);
        formMongoService.record(doc);

        return sessions.issueSessionTokens(user.getId(), deviceInfo);
    }
}
