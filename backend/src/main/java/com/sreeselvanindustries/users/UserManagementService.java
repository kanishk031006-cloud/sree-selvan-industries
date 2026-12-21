package com.sreeselvanindustries.users;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.employees.EmployeeEntity;
import com.sreeselvanindustries.employees.EmployeeRepository;
import com.sreeselvanindustries.forms.FormSubmissionDocument;
import com.sreeselvanindustries.forms.FormSubmissionMongoService;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.users.UserDtos.CreateStaffUserRequest;
import com.sreeselvanindustries.users.UserDtos.PermissionSummary;
import com.sreeselvanindustries.users.UserDtos.RoleMatrixResponse;
import com.sreeselvanindustries.users.UserDtos.RoleSummary;
import com.sreeselvanindustries.users.UserDtos.UpdateUserRolesRequest;
import com.sreeselvanindustries.users.UserDtos.UpdateUserStatusRequest;
import com.sreeselvanindustries.users.UserDtos.UserSummaryResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagementService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final EmployeeRepository employeeRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final FormSubmissionMongoService formMongoService;

    public UserManagementService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            EmployeeRepository employeeRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            FormSubmissionMongoService formMongoService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.employeeRepository = employeeRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.formMongoService = formMongoService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummaryResponse> listUsers(
            UserType userType,
            Boolean activeOnly,
            String search,
            int page,
            int size
    ) {
        String normalizedSearch = search != null && !search.isBlank() ? search.trim() : null;
        Page<UserEntity> result = userRepository.searchUsers(
                userType,
                activeOnly,
                normalizedSearch,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(result.map(this::toUserSummary));
    }

    @Transactional(readOnly = true)
    public UserSummaryResponse getUser(UUID userId) {
        UserEntity user = userRepository.findWithRolesById(userId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserSummary(user);
    }

    @Transactional(readOnly = true)
    public RoleMatrixResponse getRoleMatrix() {
        List<RoleSummary> roles = roleRepository.findAllByOrderByCodeAsc().stream()
                .map(role -> new RoleSummary(
                        role.getId(),
                        role.getCode(),
                        role.getName(),
                        role.getDescription(),
                        role.isSystem(),
                        role.getPermissions().stream().map(permission -> permission.getCode()).collect(Collectors.toSet())
                ))
                .toList();

        List<PermissionSummary> permissions = permissionRepository.findAllByOrderByModuleAscCodeAsc().stream()
                .map(p -> new PermissionSummary(p.getId(), p.getCode(), p.getModule(), p.getDescription()))
                .toList();

        return new RoleMatrixResponse(roles, permissions);
    }

    @Transactional
    public UserSummaryResponse createStaffUser(CreateStaffUserRequest req, SecurityUserPrincipal actor) {
        String normalizedPhone = PhoneNormalizer.normalize(req.phone());
        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new ConflictException("A user with this phone number already exists");
        }
        String normalizedEmail = req.email() != null && !req.email().isBlank() ? req.email().trim().toLowerCase() : null;
        if (normalizedEmail != null && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A user with this email already exists");
        }

        String encodedPassword = passwordEncoder.encode(req.password());
        Set<RoleEntity> roles = resolveRoles(req.roleCodes(), actor);
        UserEntity user = new UserEntity();
        user.setFullName(req.fullName().trim());
        user.setPhone(normalizedPhone);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(encodedPassword);
        user.setUserType(UserType.INTERNAL);
        user.setStatus(UserStatus.ACTIVE);
        user.setActive(true);
        user.setRoles(roles);

        UserEntity savedUser = userRepository.save(user);

        EmployeeEntity savedEmployee = null;
        if (req.createEmployeeProfile()) {
            EmployeeEntity employee = new EmployeeEntity();
            employee.setUserId(savedUser.getId());
            employee.setEmployeeCode(CodeGenerator.nextCode("EMP"));
            employee.setDesignation(req.designation() != null && !req.designation().isBlank()
                    ? req.designation().trim()
                    : "Fabrication Staff");
            employee.setDepartment(req.department() != null && !req.department().isBlank()
                    ? req.department().trim()
                    : "Workshop");
            employee.setSkillSet(req.skillSet());
            employee.setJoiningDate(req.joiningDate() != null ? req.joiningDate() : LocalDate.now());
            employee.setDailyWageRate(req.dailyWageRate() != null ? req.dailyWageRate() : BigDecimal.ZERO);
            employee.setAvailable(true);
            employee.setActive(true);
            savedEmployee = employeeRepository.save(employee);
        }

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "USER_STAFF_CREATED",
                "USER",
                savedUser.getId(),
                null,
                Map.of("phone", normalizedPhone, "roles", req.roleCodes(), "employeeProfile", req.createEmployeeProfile()),
                "Provisioned staff account " + savedUser.getFullName()
        );

        Set<String> resolvedRoleCodes = roles.stream().map(role -> role.getCode()).collect(Collectors.toSet());
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("fullName", savedUser.getFullName());
        formData.put("phone", normalizedPhone);
        if (normalizedEmail != null) formData.put("email", normalizedEmail);
        formData.put("roles", resolvedRoleCodes);
        formData.put("createEmployeeProfile", req.createEmployeeProfile());
        if (savedEmployee != null) {
            formData.put("employeeCode", savedEmployee.getEmployeeCode());
            formData.put("designation", savedEmployee.getDesignation());
            formData.put("department", savedEmployee.getDepartment());
            if (savedEmployee.getSkillSet() != null) formData.put("skillSet", savedEmployee.getSkillSet());
        }
        formData.put("passwordProvided", true);

        FormSubmissionDocument doc = new FormSubmissionDocument();
        doc.setCategory("EMPLOYEE");
        doc.setFormType("EMPLOYEE_FORM");
        doc.setAction("CREATE");
        doc.setSourceForm("Admin Staff & Employee Form");
        doc.setStatus("SUCCESS");
        doc.setFullName(savedUser.getFullName());
        doc.setIdentifier(normalizedEmail != null ? normalizedEmail : normalizedPhone);
        doc.setPhone(normalizedPhone);
        doc.setEmail(normalizedEmail);
        doc.setRoles(resolvedRoleCodes);
        doc.setUserId(savedUser.getId());
        if (savedEmployee != null) {
            doc.setEmployeeId(savedEmployee.getId());
            doc.setEmployeeCode(savedEmployee.getEmployeeCode());
            doc.setDesignation(savedEmployee.getDesignation());
            doc.setDepartment(savedEmployee.getDepartment());
            doc.setSkillSet(savedEmployee.getSkillSet());
        }
        doc.setPasswordHash(encodedPassword);
        doc.setFormData(formData);
        formMongoService.record(doc);

        return toUserSummary(savedUser);
    }

    @Transactional
    public UserSummaryResponse updateUserRoles(UUID userId, UpdateUserRolesRequest req, SecurityUserPrincipal actor) {
        UserEntity user = userRepository.findWithRolesById(userId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean currentlyOwner = user.getRoles().stream().anyMatch(r -> "OWNER".equals(r.getCode()));
        Set<RoleEntity> newRoles = resolveRoles(req.roleCodes(), actor);
        boolean willBeOwner = newRoles.stream().anyMatch(r -> "OWNER".equals(r.getCode()));

        if (currentlyOwner && !willBeOwner) {
            if (!actor.hasRole("OWNER")) {
                throw new BusinessRuleException("Only an Owner can modify another Owner's roles");
            }
            long activeOwners = countActiveOwners();
            if (activeOwners <= 1) {
                throw new BusinessRuleException("At least one active Owner account must remain");
            }
        }

        Set<String> beforeRoles = user.getRoles().stream().map(role -> role.getCode()).collect(Collectors.toSet());
        user.setRoles(newRoles);
        UserEntity saved = userRepository.save(user);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "USER_ROLES_UPDATED",
                "USER",
                saved.getId(),
                Map.of("roles", beforeRoles),
                Map.of("roles", req.roleCodes()),
                "Updated roles for " + saved.getFullName()
        );

        return toUserSummary(saved);
    }

    @Transactional
    public UserSummaryResponse updateUserStatus(UUID userId, UpdateUserStatusRequest req, SecurityUserPrincipal actor) {
        if (actor.getUserId().equals(userId) && (!req.active() || req.status() != UserStatus.ACTIVE)) {
            throw new BusinessRuleException("You cannot deactivate or lock your own account");
        }

        UserEntity user = userRepository.findWithRolesById(userId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean isOwner = user.getRoles().stream().anyMatch(r -> "OWNER".equals(r.getCode()));
        if (isOwner && (!req.active() || req.status() != UserStatus.ACTIVE)) {
            if (!actor.hasRole("OWNER")) {
                throw new BusinessRuleException("Only an Owner can deactivate or lock an Owner account");
            }
            if (countActiveOwners() <= 1) {
                throw new BusinessRuleException("Cannot deactivate the last active Owner account");
            }
        }

        Map<String, Object> before = Map.of("status", user.getStatus().name(), "active", user.isActive());
        user.setStatus(req.status());
        user.setActive(req.active());
        UserEntity saved = userRepository.save(user);

        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "USER_STATUS_UPDATED",
                "USER",
                saved.getId(),
                before,
                Map.of("status", saved.getStatus().name(), "active", saved.isActive()),
                "Updated account status for " + saved.getFullName()
        );

        return toUserSummary(saved);
    }

    private Set<RoleEntity> resolveRoles(Set<String> roleCodes, SecurityUserPrincipal actor) {
        Set<RoleEntity> roles = new HashSet<>();
        for (String rawCode : roleCodes) {
            String code = rawCode.trim().toUpperCase();
            if ("OWNER".equals(code) && !actor.hasRole("OWNER")) {
                throw new BusinessRuleException("Only an existing Owner can assign the OWNER role");
            }
            if ("CUSTOMER".equals(code)) {
                throw new BusinessRuleException("Staff provisioning cannot assign the CUSTOMER role");
            }
            RoleEntity role = roleRepository.findByCode(code)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + code));
            roles.add(role);
        }
        return roles;
    }

    private long countActiveOwners() {
        return userRepository.searchUsers(UserType.INTERNAL, true, null, PageRequest.of(0, 100))
                .stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> "OWNER".equals(r.getCode())))
                .count();
    }

    private UserSummaryResponse toUserSummary(UserEntity user) {
        var employeeOpt = employeeRepository.findByUserIdAndDeletedAtIsNull(user.getId());
        var customerOpt = customerRepository.findByUserIdAndDeletedAtIsNull(user.getId());
        return new UserSummaryResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getUserType(),
                user.getStatus(),
                user.isActive(),
                user.isPhoneVerified(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getRoles().stream().map(role -> role.getCode()).collect(Collectors.toSet()),
                employeeOpt.map(employee -> employee.getId()).orElse(null),
                employeeOpt.map(employee -> employee.getEmployeeCode()).orElse(null),
                customerOpt.map(c -> c.getId()).orElse(null)
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
