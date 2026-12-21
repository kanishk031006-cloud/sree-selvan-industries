package com.sreeselvanindustries.employees;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.ConflictException;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.employees.EmployeeDtos.CreateEmployeeRequest;
import com.sreeselvanindustries.employees.EmployeeDtos.EmployeeSummaryResponse;
import com.sreeselvanindustries.employees.EmployeeDtos.UpdateEmployeeRequest;
import com.sreeselvanindustries.forms.FormSubmissionDocument;
import com.sreeselvanindustries.forms.FormSubmissionMongoService;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.users.RoleEntity;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import com.sreeselvanindustries.users.UserType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final FormSubmissionMongoService formMongoService;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            AuditService auditService,
            FormSubmissionMongoService formMongoService
    ) {
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.formMongoService = formMongoService;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeSummaryResponse> listEmployees(
            String department,
            Boolean availableOnly,
            String search,
            int page,
            int size
    ) {
        String normalizedDept = department != null && !department.isBlank() ? department.trim() : null;
        String normalizedSearch = search != null && !search.isBlank() ? search.trim() : null;
        Page<EmployeeEntity> result = employeeRepository.searchEmployees(
                normalizedDept,
                availableOnly,
                null,
                normalizedSearch,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(result.map(this::toSummary));
    }

    @Transactional(readOnly = true)
    public EmployeeSummaryResponse getMyProfile(SecurityUserPrincipal principal) {
        EmployeeEntity employee = employeeRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee profile not found for current user"));
        return toSummary(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeSummaryResponse getEmployee(UUID employeeId, SecurityUserPrincipal principal) {
        EmployeeEntity employee = findActiveEmployee(employeeId);
        enforceReadAccess(employee, principal);
        return toSummary(employee);
    }

    @Transactional
    public EmployeeSummaryResponse createEmployee(CreateEmployeeRequest req, SecurityUserPrincipal actor) {
        UserEntity user = userRepository.findWithRolesById(req.userId())
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        if (user.getUserType() != UserType.INTERNAL) {
            throw new BusinessRuleException("Employee profiles can only be created for internal staff users");
        }
        if (employeeRepository.findByUserIdAndDeletedAtIsNull(user.getId()).isPresent()) {
            throw new ConflictException("An employee profile already exists for this user");
        }

        EmployeeEntity employee = new EmployeeEntity();
        employee.setUserId(user.getId());
        employee.setEmployeeCode(CodeGenerator.nextCode("EMP"));
        employee.setDesignation(req.designation().trim());
        employee.setDepartment(req.department().trim());
        employee.setSkillSet(req.skillSet());
        employee.setJoiningDate(req.joiningDate() != null ? req.joiningDate() : LocalDate.now());
        employee.setDailyWageRate(req.dailyWageRate() != null ? req.dailyWageRate() : BigDecimal.ZERO);
        employee.setAvailable(true);
        employee.setActive(true);

        EmployeeEntity saved = employeeRepository.save(employee);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "EMPLOYEE_CREATED",
                "EMPLOYEE",
                saved.getId(),
                null,
                Map.of("employeeCode", saved.getEmployeeCode(), "department", saved.getDepartment()),
                "Created employee profile " + saved.getEmployeeCode()
        );
        EmployeeSummaryResponse summary = toSummary(saved);
        recordEmployeeForm("CREATE", "Admin Employee Form", summary);
        return summary;
    }

    @Transactional
    public EmployeeSummaryResponse updateEmployee(
            UUID employeeId,
            UpdateEmployeeRequest req,
            SecurityUserPrincipal actor
    ) {
        EmployeeEntity employee = findActiveEmployee(employeeId);
        employee.setDesignation(req.designation().trim());
        employee.setDepartment(req.department().trim());
        employee.setSkillSet(req.skillSet());
        if (req.dailyWageRate() != null) {
            employee.setDailyWageRate(req.dailyWageRate());
        }
        employee.setAvailable(req.available());
        employee.setActive(req.active());

        EmployeeEntity saved = employeeRepository.save(employee);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "EMPLOYEE_UPDATED",
                "EMPLOYEE",
                saved.getId(),
                null,
                Map.of("employeeCode", saved.getEmployeeCode(), "available", saved.isAvailable(), "active", saved.isActive()),
                "Updated employee profile " + saved.getEmployeeCode()
        );
        EmployeeSummaryResponse summary = toSummary(saved);
        recordEmployeeForm("UPDATE", "Admin Employee Update Form", summary);
        return summary;
    }

    @Transactional
    public EmployeeSummaryResponse updateAvailability(
            UUID employeeId,
            boolean available,
            SecurityUserPrincipal actor
    ) {
        EmployeeEntity employee = findActiveEmployee(employeeId);
        enforceReadAccess(employee, actor);
        employee.setAvailable(available);
        EmployeeSummaryResponse summary = toSummary(employeeRepository.save(employee));
        recordEmployeeForm("AVAILABILITY", "Admin Employee Availability Form", summary);
        return summary;
    }

    private void recordEmployeeForm(String action, String sourceForm, EmployeeSummaryResponse summary) {
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("employeeCode", summary.employeeCode());
        formData.put("fullName", summary.fullName());
        if (summary.phone() != null) formData.put("phone", summary.phone());
        if (summary.email() != null) formData.put("email", summary.email());
        formData.put("designation", summary.designation());
        formData.put("department", summary.department());
        if (summary.skillSet() != null) formData.put("skillSet", summary.skillSet());
        formData.put("available", summary.available());
        formData.put("active", summary.active());
        formData.put("roles", summary.roles());

        FormSubmissionDocument doc = new FormSubmissionDocument();
        doc.setCategory("EMPLOYEE");
        doc.setFormType("EMPLOYEE_FORM");
        doc.setAction(action);
        doc.setSourceForm(sourceForm);
        doc.setStatus("SUCCESS");
        doc.setFullName(summary.fullName());
        doc.setIdentifier(summary.employeeCode());
        doc.setPhone(summary.phone());
        doc.setEmail(summary.email());
        doc.setEmployeeCode(summary.employeeCode());
        doc.setDesignation(summary.designation());
        doc.setDepartment(summary.department());
        doc.setSkillSet(summary.skillSet());
        doc.setRoles(summary.roles());
        doc.setUserId(summary.userId());
        doc.setEmployeeId(summary.id());
        doc.setFormData(formData);
        formMongoService.record(doc);
    }

    private EmployeeEntity findActiveEmployee(UUID id) {
        return employeeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
    }

    private static void enforceReadAccess(EmployeeEntity employee, SecurityUserPrincipal principal) {
        boolean isLeadership = principal.getRoleCodes().stream()
                .anyMatch(r -> Set.of("OWNER", "ADMIN", "MANAGER", "PRODUCTION_SUPERVISOR", "SUPERVISOR").contains(r));
        if (!isLeadership && !employee.getUserId().equals(principal.getUserId())) {
            throw new BusinessRuleException("You do not have access to this employee profile");
        }
    }

    private EmployeeSummaryResponse toSummary(EmployeeEntity e) {
        UserEntity user = userRepository.findWithRolesById(e.getUserId()).orElse(null);
        return new EmployeeSummaryResponse(
                e.getId(),
                e.getUserId(),
                e.getEmployeeCode(),
                user != null ? user.getFullName() : "Unknown",
                user != null ? user.getPhone() : null,
                user != null ? user.getEmail() : null,
                e.getDesignation(),
                e.getDepartment(),
                e.getSkillSet(),
                e.getJoiningDate(),
                e.getDailyWageRate(),
                e.isAvailable(),
                e.isActive(),
                user != null ? user.getRoles().stream().map(RoleEntity::getCode).collect(Collectors.toSet()) : Set.of(),
                e.getCreatedAt()
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
