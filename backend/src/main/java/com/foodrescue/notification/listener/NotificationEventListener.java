package com.foodrescue.notification.listener;

import com.foodrescue.contract.event.DomainEvent;
import com.foodrescue.contract.event.DonationExpiringSoonEvent;
import com.foodrescue.notification.entity.Notification;
import com.foodrescue.notification.factory.NotificationFactory;
import com.foodrescue.notification.repository.NotificationRepository;
import com.foodrescue.request.entity.RequestStatus;
import com.foodrescue.request.repository.RequestRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Observer pattern: reacts to domain events only after the publishing transaction has committed, so a
 * rolled-back business operation never produces a notification, and a notification failure can never
 * roll back business data.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationFactory factory;
    private final NotificationRepository notifications;
    private final RequestRepository requests;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(DomainEvent event) {
        try {
            List<Notification> toSave = new ArrayList<>(factory.create(event));
            if (event instanceof DonationExpiringSoonEvent e) {
                requests.findRecipientIdsByDonationAndStatuses(e.donationId(),
                                List.of(RequestStatus.PENDING, RequestStatus.ACCEPTED))
                        .forEach(recipientId -> toSave.add(factory.expiringForRecipient(e, recipientId)));
            }
            notifications.saveAll(toSave);
        } catch (RuntimeException ex) {
            log.error("Failed to create notifications for {}", event, ex);
        }
    }
}
