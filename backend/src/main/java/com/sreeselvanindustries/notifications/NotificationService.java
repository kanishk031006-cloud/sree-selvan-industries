package com.sreeselvanindustries.notifications;

import com.sreeselvanindustries.common.ResourceNotFoundException;
import com.sreeselvanindustries.notifications.NotificationDtos.NotificationFeedResponse;
import com.sreeselvanindustries.notifications.NotificationDtos.NotificationResponse;
import com.sreeselvanindustries.security.SecurityUserPrincipal;
import com.sreeselvanindustries.users.UserEntity;
import com.sreeselvanindustries.users.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ObjectProvider<SimpMessagingTemplate> messagingTemplateProvider;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            ObjectProvider<SimpMessagingTemplate> messagingTemplateProvider
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.messagingTemplateProvider = messagingTemplateProvider;
    }

    @Transactional
    public void notifyUser(
            UUID userId,
            String category,
            String title,
            String message,
            String referenceType,
            UUID referenceId,
            String actionUrl
    ) {
        if (userId == null) {
            return;
        }
        NotificationEntity entity = new NotificationEntity();
        entity.setUserId(userId);
        entity.setCategory(category);
        entity.setTitle(title);
        entity.setMessage(message);
        entity.setReferenceType(referenceType);
        entity.setReferenceId(referenceId);
        entity.setActionUrl(actionUrl);
        entity.setRead(false);
        NotificationEntity saved = notificationRepository.save(entity);

        SimpMessagingTemplate ws = messagingTemplateProvider.getIfAvailable();
        if (ws != null) {
            ws.convertAndSend("/topic/notifications/" + userId, toResponse(saved));
        }
    }

    @Transactional
    public void notifyRoleStaff(
            List<String> roleCodes,
            String category,
            String title,
            String message,
            String referenceType,
            UUID referenceId,
            String actionUrl
    ) {
        for (UserEntity user : userRepository.findAll()) {
            if (!user.isActive()) continue;
            boolean matches = user.getRoles().stream().anyMatch(r -> roleCodes.contains(r.getCode()));
            if (matches) {
                notifyUser(user.getId(), category, title, message, referenceType, referenceId, actionUrl);
            }
        }
    }

    @Transactional(readOnly = true)
    public NotificationFeedResponse listMyNotifications(SecurityUserPrincipal principal) {
        boolean isPrivileged = principal.hasAnyRole("OWNER", "ADMIN", "MANAGER");
        List<NotificationEntity> entities = isPrivileged
                ? notificationRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream().limit(100).toList()
                : notificationRepository.findTop100ByUserIdOrderByCreatedAtDesc(principal.getUserId());
        long unread = entities.stream().filter(n -> !n.isRead()).count();
        return new NotificationFeedResponse(unread, entities.stream().map(this::toResponse).toList());
    }

    @Transactional
    public NotificationResponse markRead(UUID id, SecurityUserPrincipal principal) {
        NotificationEntity n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        boolean isPrivileged = principal.hasAnyRole("OWNER", "ADMIN", "MANAGER");
        if (!isPrivileged && !principal.getUserId().equals(n.getUserId())) {
            throw new AccessDeniedException("Cannot modify another user's notification");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(Instant.now());
            n = notificationRepository.save(n);
        }
        return toResponse(n);
    }

    @Transactional
    public int markAllRead(SecurityUserPrincipal principal) {
        List<NotificationEntity> unread = notificationRepository.findByUserIdAndIsReadFalse(principal.getUserId());
        Instant now = Instant.now();
        for (NotificationEntity n : unread) {
            n.setRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
        return unread.size();
    }

    private NotificationResponse toResponse(NotificationEntity n) {
        return new NotificationResponse(
                n.getId(),
                n.getUserId(),
                n.getCategory(),
                n.getTitle(),
                n.getMessage(),
                n.getReferenceType(),
                n.getReferenceId(),
                n.getActionUrl(),
                n.isRead(),
                n.getReadAt(),
                n.getCreatedAt()
        );
    }
}
