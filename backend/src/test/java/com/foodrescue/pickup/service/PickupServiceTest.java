package com.foodrescue.pickup.service;

import com.foodrescue.common.exception.ApiException;
import com.foodrescue.contract.DonationInventoryService;
import com.foodrescue.contract.DonationView;
import com.foodrescue.donation.entity.DonationStatus;
import com.foodrescue.pickup.entity.PickupStatus;
import com.foodrescue.pickup.entity.PickupTask;
import com.foodrescue.pickup.repository.PickupTaskRepository;
import com.foodrescue.request.entity.DonationRequest;
import com.foodrescue.request.entity.RequestStatus;
import com.foodrescue.request.repository.RequestRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PickupServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-01T10:00:00Z");
    private static final Long VOLUNTEER = 7L;

    @Mock PickupTaskRepository tasks;
    @Mock RequestRepository requests;
    @Mock DonationInventoryService inventory;
    @Mock ApplicationEventPublisher publisher;
    private PickupService service;

    @BeforeEach
    void setUp() {
        service = new PickupService(tasks, requests, inventory, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private PickupTask task(PickupStatus status, Long volunteerId) {
        PickupTask t = PickupTask.builder().requestId(10L).status(status).volunteerId(volunteerId).build();
        t.setId(1L);
        when(tasks.findByIdForUpdate(1L)).thenReturn(Optional.of(t));
        return t;
    }

    private DonationRequest request() {
        DonationRequest r = DonationRequest.builder().donationId(20L).recipientId(30L)
                .quantityRequested(new BigDecimal("4")).status(RequestStatus.ACCEPTED).build();
        r.setId(10L);
        return r;
    }

    private DonationView donationWithNothingLeft() {
        return new DonationView(20L, 40L, "Rice", "kg", DonationStatus.RESERVED, new BigDecimal("4"), BigDecimal.ZERO,
                NOW.plus(5, ChronoUnit.HOURS), "addr", NOW, NOW.plus(2, ChronoUnit.HOURS));
    }

    @Test
    void volunteerCanTakeAnOpenTask() {
        PickupTask t = task(PickupStatus.OPEN, null);
        when(requests.findById(10L)).thenReturn(Optional.of(request()));
        when(inventory.getForRequest(20L)).thenReturn(donationWithNothingLeft());

        service.accept(VOLUNTEER, 1L);

        assertEquals(PickupStatus.ASSIGNED, t.getStatus());
        assertEquals(VOLUNTEER, t.getVolunteerId());
    }

    @Test
    void foodCannotBeDeliveredBeforeItIsPickedUp() {
        task(PickupStatus.ASSIGNED, VOLUNTEER);
        when(tasks.findRequestIdByTaskId(1L)).thenReturn(Optional.of(10L));
        when(requests.findByIdForUpdate(10L)).thenReturn(Optional.of(request()));
        ApiException ex = assertThrows(ApiException.class, () -> service.markDelivered(VOLUNTEER, 1L));
        assertEquals("INVALID_STATUS_TRANSITION", ex.getCode());
    }

    @Test
    void deliveryCompletesTheRequestAndTheDonation() {
        PickupTask t = task(PickupStatus.PICKED_UP, VOLUNTEER);
        DonationRequest r = request();
        when(tasks.findRequestIdByTaskId(1L)).thenReturn(Optional.of(10L));
        when(requests.findByIdForUpdate(10L)).thenReturn(Optional.of(r));
        when(inventory.getForRequest(20L)).thenReturn(donationWithNothingLeft());
        when(requests.countByDonationIdAndStatus(20L, RequestStatus.ACCEPTED)).thenReturn(0L);

        service.markDelivered(VOLUNTEER, 1L);

        assertEquals(PickupStatus.DELIVERED, t.getStatus());
        assertEquals(RequestStatus.COMPLETED, r.getStatus());
        verify(inventory).markCompleted(20L);
    }
}
