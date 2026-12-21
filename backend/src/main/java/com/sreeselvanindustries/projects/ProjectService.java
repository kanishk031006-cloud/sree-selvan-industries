package com.sreeselvanindustries.projects;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.CodeGenerator;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.common.PhoneNormalizer;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.projects.ProjectDtos.CreateProjectRequest;
import com.sreeselvanindustries.projects.ProjectDtos.ProjectSummaryResponse;
import com.sreeselvanindustries.projects.ProjectDtos.PublicProjectShowcaseItem;
import com.sreeselvanindustries.projects.ProjectDtos.UpdateProjectRequest;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {

    private final CustomerProjectRepository projectRepository;
    private final CustomerRepository customerRepository;
    private final AuditService auditService;

    public ProjectService(
            CustomerProjectRepository projectRepository,
            CustomerRepository customerRepository,
            AuditService auditService
    ) {
        this.projectRepository = projectRepository;
        this.customerRepository = customerRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<PublicProjectShowcaseItem> listPublicShowcase(int limit) {
        return projectRepository.searchProjects(
                        null,
                        ProjectStatus.COMPLETED,
                        null,
                        PageRequest.of(0, Math.min(Math.max(limit, 1), 24), Sort.by(Sort.Direction.DESC, "createdAt"))
                )
                .stream()
                .map(p -> new PublicProjectShowcaseItem(
                        p.getId(),
                        p.getProjectCode(),
                        p.getProjectName(),
                        p.getProjectType(),
                        p.getExpectedStart(),
                        p.getExpectedEnd(),
                        p.getStatus()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectSummaryResponse> listProjects(
            UUID customerId,
            ProjectStatus status,
            String search,
            int page,
            int size,
            SecurityUserPrincipal principal
    ) {
        UUID scopedCustomerId = customerId;
        if (!isInternalStaff(principal)) {
            CustomerEntity ownCustomer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
            scopedCustomerId = ownCustomer.getId();
        }
        String normalizedSearch = search != null && !search.isBlank() ? search.trim() : null;
        Page<CustomerProjectEntity> result = projectRepository.searchProjects(
                scopedCustomerId,
                status,
                normalizedSearch,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return PageResponse.from(result.map(this::toSummary));
    }

    @Transactional(readOnly = true)
    public ProjectSummaryResponse getProject(UUID projectId, SecurityUserPrincipal principal) {
        CustomerProjectEntity project = projectRepository.findByIdAndIsActiveTrue(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        enforceProjectAccess(project, principal);
        return toSummary(project);
    }

    @Transactional
    public ProjectSummaryResponse createProject(CreateProjectRequest req, SecurityUserPrincipal actor) {
        UUID targetCustomerId;
        if (isInternalStaff(actor)) {
            if (req.customerId() == null) {
                throw new BusinessRuleException("Customer ID is required when creating a project as staff");
            }
            targetCustomerId = req.customerId();
        } else {
            CustomerEntity ownCustomer = customerRepository.findByUserIdAndDeletedAtIsNull(actor.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
            targetCustomerId = ownCustomer.getId();
        }

        customerRepository.findByIdAndDeletedAtIsNull(targetCustomerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        CustomerProjectEntity project = new CustomerProjectEntity();
        project.setCustomerId(targetCustomerId);
        project.setProjectCode(CodeGenerator.nextCode("PRJ"));
        project.setProjectName(req.projectName().trim());
        project.setProjectType(req.projectType() != null && !req.projectType().isBlank() ? req.projectType().trim() : null);
        project.setSiteAddressId(req.siteAddressId());
        project.setSiteEngineer(req.siteEngineer() != null && !req.siteEngineer().isBlank() ? req.siteEngineer().trim() : null);
        project.setSitePhone(req.sitePhone() != null && !req.sitePhone().isBlank()
                ? PhoneNormalizer.normalize(req.sitePhone())
                : null);
        project.setExpectedStart(req.expectedStart());
        project.setExpectedEnd(req.expectedEnd());
        project.setStatus(ProjectStatus.ACTIVE);
        project.setNotes(req.notes());
        project.setActive(true);

        CustomerProjectEntity saved = projectRepository.save(project);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "PROJECT_CREATED",
                "PROJECT",
                saved.getId(),
                null,
                Map.of("projectCode", saved.getProjectCode(), "customerId", saved.getCustomerId()),
                "Created project " + saved.getProjectName()
        );
        return toSummary(saved);
    }

    @Transactional
    public ProjectSummaryResponse updateProject(
            UUID projectId,
            UpdateProjectRequest req,
            SecurityUserPrincipal actor
    ) {
        CustomerProjectEntity project = projectRepository.findByIdAndIsActiveTrue(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        enforceProjectAccess(project, actor);

        project.setProjectName(req.projectName().trim());
        project.setProjectType(req.projectType() != null && !req.projectType().isBlank() ? req.projectType().trim() : null);
        project.setSiteAddressId(req.siteAddressId());
        project.setSiteEngineer(req.siteEngineer() != null && !req.siteEngineer().isBlank() ? req.siteEngineer().trim() : null);
        project.setSitePhone(req.sitePhone() != null && !req.sitePhone().isBlank()
                ? PhoneNormalizer.normalize(req.sitePhone())
                : null);
        project.setExpectedStart(req.expectedStart());
        project.setExpectedEnd(req.expectedEnd());
        project.setStatus(req.status());
        project.setNotes(req.notes());

        CustomerProjectEntity saved = projectRepository.save(project);
        auditService.record(
                actor.getUserId(),
                actorRole(actor),
                "PROJECT_UPDATED",
                "PROJECT",
                saved.getId(),
                null,
                Map.of("projectCode", saved.getProjectCode(), "status", saved.getStatus().name()),
                "Updated project " + saved.getProjectName()
        );
        return toSummary(saved);
    }

    private void enforceProjectAccess(CustomerProjectEntity project, SecurityUserPrincipal principal) {
        if (isInternalStaff(principal)) {
            return;
        }
        CustomerEntity ownCustomer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
        if (!project.getCustomerId().equals(ownCustomer.getId())) {
            throw new BusinessRuleException("You do not have access to this project");
        }
    }

    private static boolean isInternalStaff(SecurityUserPrincipal principal) {
        return principal.getRoleCodes().stream().anyMatch(r -> !"CUSTOMER".equals(r));
    }

    private ProjectSummaryResponse toSummary(CustomerProjectEntity p) {
        String customerName = customerRepository.findByIdAndDeletedAtIsNull(p.getCustomerId())
                .map(CustomerEntity::getFullName)
                .orElse("Customer");
        return new ProjectSummaryResponse(
                p.getId(),
                p.getCustomerId(),
                customerName,
                p.getProjectCode(),
                p.getProjectName(),
                p.getProjectType(),
                p.getSiteAddressId(),
                p.getSiteEngineer(),
                p.getSitePhone(),
                p.getExpectedStart(),
                p.getExpectedEnd(),
                p.getStatus(),
                p.getNotes(),
                p.getCreatedAt()
        );
    }

    private static String actorRole(SecurityUserPrincipal actor) {
        return actor.getRoleCodes().stream().findFirst().orElse("SYSTEM");
    }
}
