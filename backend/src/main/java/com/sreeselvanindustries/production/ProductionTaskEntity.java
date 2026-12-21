package com.sreeselvanindustries.production;

import com.sreeselvanindustries.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "production_tasks")
public class ProductionTaskEntity extends BaseEntity {

    @Column(name = "work_order_id", nullable = false)
    private UUID workOrderId;

    @Column(name = "stage_name", nullable = false, length = 40)
    private String stageName;

    @Column(name = "task_title", nullable = false, length = 180)
    private String taskTitle;

    @Column(name = "task_description")
    private String taskDescription;

    @Column(name = "sequence_order", nullable = false)
    private int sequenceOrder = 1;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "planned_end_date")
    private LocalDate plannedEndDate;

    @Column(name = "actual_completed_at")
    private Instant actualCompletedAt;

    public UUID getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(UUID workOrderId) { this.workOrderId = workOrderId; }
    public String getStageName() { return stageName; }
    public void setStageName(String stageName) { this.stageName = stageName; }
    public String getTaskTitle() { return taskTitle; }
    public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }
    public String getTaskDescription() { return taskDescription; }
    public void setTaskDescription(String taskDescription) { this.taskDescription = taskDescription; }
    public int getSequenceOrder() { return sequenceOrder; }
    public void setSequenceOrder(int sequenceOrder) { this.sequenceOrder = sequenceOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getPlannedEndDate() { return plannedEndDate; }
    public void setPlannedEndDate(LocalDate plannedEndDate) { this.plannedEndDate = plannedEndDate; }
    public Instant getActualCompletedAt() { return actualCompletedAt; }
    public void setActualCompletedAt(Instant actualCompletedAt) { this.actualCompletedAt = actualCompletedAt; }
}
