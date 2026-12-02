package com.foodrescue.notification.dto;

import com.foodrescue.notification.entity.Notification;
import com.foodrescue.notification.entity.NotificationType;
import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() { }

    public record NotificationResponse(Long id, NotificationType type, String message, boolean read,
                                       String refType, Long refId, Instant createdAt) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getType(), n.getMessage(), n.isReadFlag(),
                    n.getRefType(), n.getRefId(), n.getCreatedAt());
        }
    }

    public record UnreadCount(long count) { }
}
