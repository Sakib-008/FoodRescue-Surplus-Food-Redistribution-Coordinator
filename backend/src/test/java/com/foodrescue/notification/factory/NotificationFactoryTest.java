package com.foodrescue.notification.factory;

import com.foodrescue.contract.event.PickupAssignedEvent;
import com.foodrescue.contract.event.RequestDecidedEvent;
import com.foodrescue.contract.event.RequestDecidedEvent.Decision;
import com.foodrescue.contract.event.RequestSubmittedEvent;
import com.foodrescue.notification.entity.Notification;
import com.foodrescue.notification.entity.NotificationType;
import com.foodrescue.notification.flyweight.NotificationTemplate;
import com.foodrescue.notification.flyweight.NotificationTemplateFactory;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class NotificationFactoryTest {

    private static final Long DONOR = 1L, RECIPIENT = 2L, VOLUNTEER = 3L;
    private final NotificationFactory factory = new NotificationFactory();

    @Test
    void eachEventNotifiesTheRightPeople() {
        Notification submitted = factory.create(new RequestSubmittedEvent(9L, 5L, DONOR, RECIPIENT, "Rice")).get(0);
        assertEquals(DONOR, submitted.getUserId());

        Notification accepted = factory.create(new RequestDecidedEvent(9L, 5L, DONOR, RECIPIENT, "Rice", Decision.ACCEPTED)).get(0);
        assertEquals(RECIPIENT, accepted.getUserId());
        assertEquals(NotificationType.REQUEST_ACCEPTED, accepted.getType());

        List<Notification> assigned = factory.create(new PickupAssignedEvent(4L, 9L, VOLUNTEER, DONOR, RECIPIENT, "Rice"));
        assertEquals(List.of(VOLUNTEER, RECIPIENT, DONOR), assigned.stream().map(Notification::getUserId).toList());
    }

    /** Flyweight pattern: one shared template per kind of message; only the extrinsic data differs. */
    @Test
    void templatesAreSharedNotRecreated() {
        NotificationTemplate first = NotificationTemplateFactory.getTemplate("REQUEST_ACCEPTED");
        NotificationTemplate again = NotificationTemplateFactory.getTemplate("REQUEST_ACCEPTED");
        assertSame(first, again);

        int before = NotificationTemplateFactory.cachedTemplates();
        Notification forAna = first.create(10L, 1L, "Rice");
        Notification forBob = again.create(11L, 2L, "Bread");
        assertEquals(before, NotificationTemplateFactory.cachedTemplates());   // no new template objects

        assertEquals("Your request for \"Rice\" was accepted", forAna.getMessage());
        assertEquals("Your request for \"Bread\" was accepted", forBob.getMessage());
        assertEquals(10L, forAna.getUserId());
        assertEquals(11L, forBob.getUserId());
    }
}
