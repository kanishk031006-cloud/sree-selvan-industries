package com.sreeselvanindustries.production;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeAssignmentRepository extends JpaRepository<EmployeeAssignmentEntity, UUID> {
    List<EmployeeAssignmentEntity> findByTaskIdInOrderByAssignedAtDesc(List<UUID> taskIds);
    List<EmployeeAssignmentEntity> findByTaskIdOrderByAssignedAtDesc(UUID taskId);
    List<EmployeeAssignmentEntity> findByEmployeeIdOrderByAssignedAtDesc(UUID employeeId);
}
