package com.sreeselvanindustries.production;

import com.sreeselvanindustries.audit.AuditService;
import com.sreeselvanindustries.common.BusinessRuleException;
import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.employees.EmployeeEntity;
import com.sreeselvanindustries.employees.EmployeeRepository;
import com.sreeselvanindustries.notifications.NotificationService;
import com.sreeselvanindustries.orders.OrderEntity;
import com.sreeselvanindustries.orders.OrderRepository;
import com.sreeselvanindustries.production.ProductionDtos.AssignEmployeeRequest;
import com.sreeselvanindustries.production.ProductionDtos.CreateTaskRequest;
import com.sreeselvanindustries.production.ProductionDtos.CreateWorkUpdateRequest;
import com.sreeselvanindustries.production.ProductionDtos.ProductionTaskResponse;
import com.sreeselvanindustries.production.ProductionDtos.QualityInspectionResponse;
import com.sreeselvanindustries.production.ProductionDtos.RecordQcRequest;
import com.sreeselvanindustries.production.ProductionDtos.WorkOrderResponse;
import com.sreeselvanindustries.production.ProductionDtos.WorkUpdateResponse;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductionService {

    private static final List<String> WORKFLOW_STAGES = List.of(
            "ORDER_CONFIRMED", "MATERIAL_PREPARATION", "CUTTING",
            "WELDING", "FINISHING", "QUALITY_CHECKING",
            "PRODUCTION_COMPLETED", "READY_FOR_DELIVERY"
    );

    private static final Set<String> TASK_STATUSES = Set.of("PENDING", "IN_PROGRESS", "BLOCKED", "COMPLETED");
    private static final Set<String> QC_RESULTS = Set.of("PASSED", "FAILED_REWORK", "CONDITIONAL_PASS");

    private final WorkOrderRepository workOrderRepository;
    private final ProductionTaskRepository taskRepository;
    private final EmployeeAssignmentRepository assignmentRepository;
    private final WorkUpdateRepository updateRepository;
    private final QualityInspectionRepository qcRepository;
    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ProductionService(
            WorkOrderRepository workOrderRepository,
            ProductionTaskRepository taskRepository,
            EmployeeAssignmentRepository assignmentRepository,
            WorkUpdateRepository updateRepository,
            QualityInspectionRepository qcRepository,
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.workOrderRepository = workOrderRepository;
        this.taskRepository = taskRepository;
        this.assignmentRepository = assignmentRepository;
        this.updateRepository = updateRepository;
        this.qcRepository = qcRepository;
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<WorkOrderResponse> listWorkOrders(SecurityUserPrincipal principal) {
        List<WorkOrderEntity> list;
        if (principal.hasAnyRole("OWNER", "ADMIN", "MANAGER", "PRODUCTION_SUPERVISOR", "SUPERVISOR", "STOREKEEPER")) {
            list = workOrderRepository.findAllByOrderByCreatedAtDesc();
        } else if (principal.hasRole("CUSTOMER")) {
            CustomerEntity customer = customerRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Customer profile required"));
            List<UUID> orderIds = orderRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                    .stream().map(OrderEntity::getId).toList();
            list = orderIds.isEmpty() ? List.of() : workOrderRepository.findByOrderIdInOrderByCreatedAtDesc(orderIds);
        } else {
            EmployeeEntity emp = employeeRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                    .orElseThrow(() -> new AccessDeniedException("Employee profile required"));
            Set<UUID> taskIds = assignmentRepository.findByEmployeeIdOrderByAssignedAtDesc(emp.getId()).stream()
                    .map(EmployeeAssignmentEntity::getTaskId)
                    .collect(java.util.stream.Collectors.toSet());
            Set<UUID> woIds = taskRepository.findAllById(taskIds).stream()
                    .map(ProductionTaskEntity::getWorkOrderId)
                    .collect(java.util.stream.Collectors.toSet());
            list = workOrderRepository.findAllByOrderByCreatedAtDesc().stream()
                    .filter(wo -> emp.getId().equals(wo.getSupervisorId()) || woIds.contains(wo.getId()))
                    .toList();
        }
        return list.stream().map(this::toWorkOrderResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductionTaskResponse> listMyTasks(SecurityUserPrincipal principal) {
        EmployeeEntity emp = employeeRepository.findByUserIdAndDeletedAtIsNull(principal.getUserId())
                .orElse(null);
        if (emp == null) {
            return List.of();
        }
        List<UUID> taskIds = assignmentRepository.findByEmployeeIdOrderByAssignedAtDesc(emp.getId()).stream()
                .map(EmployeeAssignmentEntity::getTaskId)
                .distinct()
                .toList();
        return taskRepository.findAllById(taskIds).stream()
                .map(this::toTaskResponse)
                .toList();
    }

    @Transactional
    public ProductionTaskResponse addTask(UUID workOrderId, CreateTaskRequest req, SecurityUserPrincipal actor) {
        workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found"));
        String stage = normalizeStage(req.stageName());
        ProductionTaskEntity task = new ProductionTaskEntity();
        task.setWorkOrderId(workOrderId);
        task.setStageName(stage);
        task.setTaskTitle(req.taskTitle().trim());
        task.setTaskDescription(req.taskDescription());
        task.setSequenceOrder(Math.max(1, req.sequenceOrder()));
        task.setStatus("PENDING");
        task.setPlannedEndDate(req.plannedEndDate());
        return toTaskResponse(taskRepository.save(task));
    }

    @Transactional
    public ProductionTaskResponse assignEmployee(UUID taskId, AssignEmployeeRequest req, SecurityUserPrincipal actor) {
        ProductionTaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Production task not found"));
        EmployeeEntity emp = employeeRepository.findByIdAndDeletedAtIsNull(req.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));

        EmployeeAssignmentEntity assignment = new EmployeeAssignmentEntity();
        assignment.setTaskId(task.getId());
        assignment.setEmployeeId(emp.getId());
        assignment.setAssignedBy(actor.getUserId());
        assignment.setStatus("ASSIGNED");
        assignment.setNotes(req.notes());
        assignmentRepository.save(assignment);

        notificationService.notifyUser(
                emp.getUserId(),
                "PRODUCTION",
                "New Task Assigned: " + task.getTaskTitle(),
                "Stage: " + task.getStageName() + (req.notes() != null ? " — " + req.notes() : ""),
                "PRODUCTION_TASK",
                task.getId(),
                "/employee/tasks"
        );
        return toTaskResponse(task);
    }

    @Transactional
    public ProductionTaskResponse updateTaskStatus(UUID taskId, String status, SecurityUserPrincipal actor) {
        ProductionTaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Production task not found"));
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!TASK_STATUSES.contains(normalized)) {
            throw new BusinessRuleException("Invalid task status: " + normalized);
        }
        task.setStatus(normalized);
        if ("COMPLETED".equals(normalized)) {
            task.setActualCompletedAt(Instant.now());
        }
        ProductionTaskEntity saved = taskRepository.save(task);
        recalculateWorkOrderProgress(saved.getWorkOrderId());
        return toTaskResponse(saved);
    }

    @Transactional
    public WorkOrderResponse postWorkUpdate(UUID workOrderId, CreateWorkUpdateRequest req, SecurityUserPrincipal actor) {
        WorkOrderEntity wo = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found"));
        String stage = normalizeStage(req.stageName());
        int pct = req.progressPct() != null ? req.progressPct() : defaultProgressForStage(stage);

        WorkUpdateEntity update = new WorkUpdateEntity();
        update.setWorkOrderId(wo.getId());
        update.setTaskId(req.taskId());
        update.setStageName(stage);
        update.setProgressPct(pct);
        update.setNotes(req.notes().trim());
        update.setUpdatedBy(actor.getUserId());
        updateRepository.save(update);

        wo.setCurrentStage(stage);
        wo.setProgressPercent(pct);
        if (wo.getActualStartAt() == null) {
            wo.setActualStartAt(Instant.now());
        }
        if ("PRODUCTION_COMPLETED".equals(stage) || "READY_FOR_DELIVERY".equals(stage)) {
            wo.setActualEndAt(Instant.now());
        }
        WorkOrderEntity savedWo = workOrderRepository.save(wo);

        OrderEntity order = orderRepository.findById(wo.getOrderId()).orElse(null);
        if (order != null) {
            order.setStatus(stage);
            orderRepository.save(order);
            customerRepository.findByIdAndDeletedAtIsNull(order.getCustomerId()).ifPresent(c ->
                    notificationService.notifyUser(
                            c.getUserId(),
                            "PRODUCTION",
                            "Production Update (" + order.getOrderNumber() + "): " + stage.replace('_', ' '),
                            pct + "% completed — " + req.notes(),
                            "WORK_ORDER",
                            wo.getId(),
                            "/customer/production"
                    )
            );
        }

        auditService.record(
                actor.getUserId(),
                actor.getRoleCodes().stream().findFirst().orElse("SYSTEM"),
                "PRODUCTION_STAGE_UPDATED",
                "WORK_ORDER",
                wo.getId(),
                null,
                Map.of("stageName", stage, "progressPercent", pct),
                "Work order " + wo.getWorkOrderNumber() + " updated to " + stage
        );
        return toWorkOrderResponse(savedWo);
    }

    @Transactional
    public QualityInspectionResponse recordQc(UUID workOrderId, RecordQcRequest req, SecurityUserPrincipal actor) {
        WorkOrderEntity wo = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found"));
        String res = req.result().trim().toUpperCase(Locale.ROOT);
        if (!QC_RESULTS.contains(res)) {
            throw new BusinessRuleException("QC result must be PASSED, FAILED_REWORK, or CONDITIONAL_PASS");
        }
        EmployeeEntity inspector = employeeRepository.findByUserIdAndDeletedAtIsNull(actor.getUserId())
                .orElseGet(() -> employeeRepository.findAll().stream().findFirst()
                        .orElseThrow(() -> new BusinessRuleException("At least one employee profile is required as QC inspector")));

        QualityInspectionEntity qc = new QualityInspectionEntity();
        qc.setWorkOrderId(wo.getId());
        qc.setInspectorId(inspector.getId());
        qc.setResult(res);
        qc.setChecklistJson(req.checklist() != null ? req.checklist() : Map.of());
        qc.setRemarks(req.remarks());
        qc.setInspectedAt(Instant.now());
        QualityInspectionEntity saved = qcRepository.save(qc);

        if ("PASSED".equals(res)) {
            wo.setCurrentStage("PRODUCTION_COMPLETED");
            wo.setProgressPercent(95);
            wo.setActualEndAt(Instant.now());
            workOrderRepository.save(wo);
            orderRepository.findById(wo.getOrderId()).ifPresent(o -> {
                o.setStatus("PRODUCTION_COMPLETED");
                orderRepository.save(o);
            });
        }

        return new QualityInspectionResponse(
                saved.getId(),
                saved.getWorkOrderId(),
                saved.getInspectorId(),
                employeeDisplayName(inspector),
                saved.getResult(),
                saved.getRemarks(),
                saved.getInspectedAt()
        );
    }

    private void recalculateWorkOrderProgress(UUID workOrderId) {
        WorkOrderEntity wo = workOrderRepository.findById(workOrderId).orElse(null);
        if (wo == null) return;
        List<ProductionTaskEntity> tasks = taskRepository.findByWorkOrderIdOrderBySequenceOrderAscCreatedAtAsc(workOrderId);
        if (tasks.isEmpty()) return;
        long done = tasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
        int computed = (int) Math.round(15 + (80.0 * done / tasks.size()));
        if (computed > wo.getProgressPercent()) {
            wo.setProgressPercent(Math.min(100, computed));
            workOrderRepository.save(wo);
        }
    }

    private String normalizeStage(String raw) {
        String s = raw.trim().toUpperCase(Locale.ROOT);
        if (!WORKFLOW_STAGES.contains(s)) {
            throw new BusinessRuleException("Unsupported stage: " + s);
        }
        return s;
    }

    private static int defaultProgressForStage(String stage) {
        return switch (stage) {
            case "ORDER_CONFIRMED" -> 15;
            case "MATERIAL_PREPARATION" -> 25;
            case "CUTTING" -> 40;
            case "WELDING" -> 58;
            case "FINISHING" -> 75;
            case "QUALITY_CHECKING" -> 88;
            case "PRODUCTION_COMPLETED" -> 95;
            case "READY_FOR_DELIVERY" -> 100;
            default -> 20;
        };
    }

    private ProductionTaskResponse toTaskResponse(ProductionTaskEntity t) {
        WorkOrderEntity wo = workOrderRepository.findById(t.getWorkOrderId()).orElse(null);
        OrderEntity order = wo != null ? orderRepository.findById(wo.getOrderId()).orElse(null) : null;
        EmployeeAssignmentEntity latestAssign = assignmentRepository.findByTaskIdOrderByAssignedAtDesc(t.getId())
                .stream().findFirst().orElse(null);
        EmployeeEntity emp = latestAssign != null
                ? employeeRepository.findByIdAndDeletedAtIsNull(latestAssign.getEmployeeId()).orElse(null)
                : null;
        return new ProductionTaskResponse(
                t.getId(),
                t.getWorkOrderId(),
                wo != null ? wo.getWorkOrderNumber() : "-",
                order != null ? order.getOrderNumber() : "-",
                t.getStageName(),
                t.getTaskTitle(),
                t.getTaskDescription(),
                t.getSequenceOrder(),
                t.getStatus(),
                t.getPlannedEndDate(),
                t.getActualCompletedAt(),
                emp != null ? emp.getId() : null,
                emp != null ? employeeDisplayName(emp) : null,
                emp != null ? emp.getEmployeeCode() : null
        );
    }

    private String employeeDisplayName(EmployeeEntity emp) {
        return userRepository.findById(emp.getUserId())
                .map(UserEntity::getFullName)
                .orElse(emp.getEmployeeCode());
    }

    private WorkOrderResponse toWorkOrderResponse(WorkOrderEntity wo) {
        OrderEntity order = orderRepository.findById(wo.getOrderId()).orElse(null);
        String customerName = order != null
                ? customerRepository.findByIdAndDeletedAtIsNull(order.getCustomerId()).map(CustomerEntity::getFullName).orElse("Customer")
                : "Customer";
        List<ProductionTaskResponse> tasks = taskRepository.findByWorkOrderIdOrderBySequenceOrderAscCreatedAtAsc(wo.getId())
                .stream().map(this::toTaskResponse).toList();
        List<WorkUpdateResponse> updates = updateRepository.findByWorkOrderIdOrderByCreatedAtDesc(wo.getId()).stream()
                .map(u -> new WorkUpdateResponse(u.getId(), u.getWorkOrderId(), u.getTaskId(), u.getStageName(), u.getProgressPct(), u.getNotes(), u.getUpdatedBy(), u.getCreatedAt()))
                .toList();
        List<QualityInspectionResponse> inspections = qcRepository.findByWorkOrderIdOrderByInspectedAtDesc(wo.getId()).stream()
                .map(q -> {
                    String name = employeeRepository.findByIdAndDeletedAtIsNull(q.getInspectorId())
                            .map(this::employeeDisplayName).orElse("Supervisor");
                    return new QualityInspectionResponse(q.getId(), q.getWorkOrderId(), q.getInspectorId(), name, q.getResult(), q.getRemarks(), q.getInspectedAt());
                })
                .toList();

        return new WorkOrderResponse(
                wo.getId(),
                wo.getWorkOrderNumber(),
                wo.getOrderId(),
                order != null ? order.getOrderNumber() : "-",
                order != null ? order.getCustomerId() : null,
                customerName,
                wo.getCurrentStage(),
                wo.getProgressPercent(),
                wo.getPlannedStartDate(),
                wo.getPlannedEndDate(),
                wo.getWorkInstructions(),
                wo.getCreatedAt(),
                tasks,
                updates,
                inspections
        );
    }
}
