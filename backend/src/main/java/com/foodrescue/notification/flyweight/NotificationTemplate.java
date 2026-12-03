package com.foodrescue.notification.flyweight;

import com.foodrescue.notification.entity.Notification;
import com.foodrescue.notification.entity.NotificationType;

/**
 * Flyweight pattern - the shared object (the lab's {@code Circle}). It holds only the INTRINSIC state that is the
 * same for every notification of one kind: its type, the text pattern and what it refers to. It is immutable, so
 * one instance can safely serve every user. The EXTRINSIC state (who receives it, food name, ids) is passed in
 * to {@link #create} and never stored here.
 */
public final class NotificationTemplate {

    private final NotificationType type;
    private final String pattern;
    private final String refType;

    NotificationTemplate(NotificationType type, String pattern, String refType) {
        this.type = type;
        this.pattern = pattern;
        this.refType = refType;
    }

    public Notification create(Long userId, Long refId, Object... values) {
        return Notification.builder()
                .userId(userId)
                .type(type)
                .message(String.format(pattern, values))
                .refType(refType)
                .refId(refId)
                .build();
    }
}
