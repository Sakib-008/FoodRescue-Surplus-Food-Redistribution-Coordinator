package com.foodrescue.notification.factory;

import com.foodrescue.contract.event.DomainEvent;
import com.foodrescue.contract.event.DonationExpiringSoonEvent;
import com.foodrescue.contract.event.PickupAssignedEvent;
import com.foodrescue.contract.event.PickupDeliveredEvent;
import com.foodrescue.contract.event.RequestDecidedEvent;
import com.foodrescue.contract.event.RequestSubmittedEvent;
import com.foodrescue.notification.entity.Notification;
import com.foodrescue.notification.flyweight.NotificationTemplate;
import com.foodrescue.notification.flyweight.NotificationTemplateFactory;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Factory pattern: the single place that decides which notifications each domain event produces (and for whom).
 * The wording comes from shared {@link NotificationTemplate} flyweights. The switch is exhaustive over the sealed
 * DomainEvent, so adding an event without handling it here is a compile error.
 */
@Component
public class NotificationFactory {

    public List<Notification> create(DomainEvent event) {
        return switch (event) {
            case RequestSubmittedEvent e -> List.of(
                    template("REQUEST_SUBMITTED").create(e.donorId(), e.requestId(), e.foodName()));
            case RequestDecidedEvent e -> switch (e.decision()) {
                case ACCEPTED -> List.of(template("REQUEST_ACCEPTED").create(e.recipientId(), e.requestId(), e.foodName()));
                case REJECTED -> List.of(template("REQUEST_REJECTED").create(e.recipientId(), e.requestId(), e.foodName()));
                case CANCELLED -> List.of(template("REQUEST_CANCELLED").create(e.donorId(), e.requestId(), e.foodName()));
            };
            case PickupAssignedEvent e -> List.of(
                    template("PICKUP_ASSIGNED_VOLUNTEER").create(e.volunteerId(), e.pickupId(), e.foodName()),
                    template("PICKUP_ASSIGNED_RECIPIENT").create(e.recipientId(), e.pickupId(), e.foodName()),
                    template("PICKUP_ASSIGNED_DONOR").create(e.donorId(), e.pickupId(), e.foodName()));
            case PickupDeliveredEvent e -> List.of(
                    template("PICKUP_DELIVERED_RECIPIENT").create(e.recipientId(), e.requestId(), e.foodName()),
                    template("PICKUP_DELIVERED_DONOR").create(e.donorId(), e.requestId(), e.foodName()));
            case DonationExpiringSoonEvent e -> List.of(
                    template("EXPIRING_DONOR").create(e.donorId(), e.donationId(), e.foodName(), e.expiryAt()));
        };
    }

    /** Extra notification for each recipient with an active request on a donation that is about to expire. */
    public Notification expiringForRecipient(DonationExpiringSoonEvent e, Long recipientId) {
        return template("EXPIRING_RECIPIENT").create(recipientId, e.donationId(), e.foodName(), e.expiryAt());
    }

    private NotificationTemplate template(String key) {
        return NotificationTemplateFactory.getTemplate(key);
    }
}
