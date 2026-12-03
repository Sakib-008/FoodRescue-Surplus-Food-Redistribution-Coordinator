package com.foodrescue.notification.flyweight;

import com.foodrescue.notification.entity.NotificationType;
import java.util.HashMap;
import java.util.Map;

/**
 * Flyweight pattern - the flyweight factory (the lab's {@code ShapeFactory.getCircle(color)}): keeps a map of the
 * templates already created and returns the existing one instead of creating a new object.
 *
 * <p>Why here: every request, pickup and expiry warning creates notifications. There are only 11 kinds of
 * message, so 11 shared template objects serve all of them instead of rebuilding the same wording each time.
 */
public final class NotificationTemplateFactory {

    private static final Map<String, NotificationTemplate> templates = new HashMap<>();

    private NotificationTemplateFactory() { }

    public static synchronized NotificationTemplate getTemplate(String key) {
        NotificationTemplate template = templates.get(key);
        if (template == null) {
            template = define(key);
            templates.put(key, template);
        }
        return template;
    }

    /** How many different templates exist so far (used by the unit test to show sharing). */
    public static synchronized int cachedTemplates() {
        return templates.size();
    }

    private static NotificationTemplate define(String key) {
        return switch (key) {
            case "REQUEST_SUBMITTED" -> new NotificationTemplate(NotificationType.REQUEST_SUBMITTED,
                    "New request received for your donation \"%s\"", "REQUEST");
            case "REQUEST_ACCEPTED" -> new NotificationTemplate(NotificationType.REQUEST_ACCEPTED,
                    "Your request for \"%s\" was accepted", "REQUEST");
            case "REQUEST_REJECTED" -> new NotificationTemplate(NotificationType.REQUEST_REJECTED,
                    "Your request for \"%s\" was rejected", "REQUEST");
            case "REQUEST_CANCELLED" -> new NotificationTemplate(NotificationType.REQUEST_CANCELLED,
                    "A request for your donation \"%s\" was cancelled", "REQUEST");
            case "PICKUP_ASSIGNED_VOLUNTEER" -> new NotificationTemplate(NotificationType.PICKUP_ASSIGNED,
                    "You are assigned to collect \"%s\"", "PICKUP");
            case "PICKUP_ASSIGNED_RECIPIENT" -> new NotificationTemplate(NotificationType.PICKUP_ASSIGNED,
                    "A volunteer will collect \"%s\" for you", "PICKUP");
            case "PICKUP_ASSIGNED_DONOR" -> new NotificationTemplate(NotificationType.PICKUP_ASSIGNED,
                    "A volunteer is assigned to collect \"%s\"", "PICKUP");
            case "PICKUP_DELIVERED_RECIPIENT" -> new NotificationTemplate(NotificationType.PICKUP_DELIVERED,
                    "\"%s\" has been delivered.", "REQUEST");
            case "PICKUP_DELIVERED_DONOR" -> new NotificationTemplate(NotificationType.PICKUP_DELIVERED,
                    "Your donation \"%s\" was delivered. Thank you!", "REQUEST");
            case "EXPIRING_DONOR" -> new NotificationTemplate(NotificationType.DONATION_EXPIRING,
                    "Your donation \"%s\" expires at %s (UTC)", "DONATION");
            case "EXPIRING_RECIPIENT" -> new NotificationTemplate(NotificationType.DONATION_EXPIRING,
                    "The donation you requested \"%s\" expires at %s (UTC)", "DONATION");
            default -> throw new IllegalArgumentException("Unknown notification template: " + key);
        };
    }
}
