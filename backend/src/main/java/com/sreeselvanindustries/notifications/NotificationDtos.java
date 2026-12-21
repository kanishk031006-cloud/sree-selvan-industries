package com.sreeselvanindustries.notifications;

import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(
            UUID id,
            UUID userId,
            String category,
            String title,
            String message,
            String referenceType,
            UUID referenceId,
            String actionUrl,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {
    }

    public record NotificationFeedResponse(
            long unreadCount,
            java.util.List<NotificationResponse> items
    ) {
    }
}
