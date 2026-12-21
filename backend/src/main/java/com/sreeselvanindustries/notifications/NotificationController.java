package com.sreeselvanindustries.notifications;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.notifications.NotificationDtos.NotificationFeedResponse;
import com.sreeselvanindustries.notifications.NotificationDtos.NotificationResponse;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Real-time and persistent notifications for Customer, Employee, and Admin portals")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "List notifications for current user (or global feed for admin/manager)")
    public ResponseEntity<ApiResponse<NotificationFeedResponse>> list() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Notifications retrieved",
                notificationService.listMyNotifications(SecurityUtils.requirePrincipal())
        ));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Notification marked read",
                notificationService.markRead(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark all unread notifications for the current user as read")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead() {
        int count = notificationService.markAllRead(SecurityUtils.requirePrincipal());
        return ResponseEntity.ok(ApiResponse.ok("Notifications marked read", Map.of("updatedCount", count)));
    }
}
