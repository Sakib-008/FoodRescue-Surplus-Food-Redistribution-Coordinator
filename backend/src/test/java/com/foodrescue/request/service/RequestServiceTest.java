package com.foodrescue.request.service;

import com.foodrescue.common.exception.ApiException;
import com.foodrescue.contract.DonationInventoryService;
import com.foodrescue.contract.DonationView;
import com.foodrescue.contract.UserDirectory;
import com.foodrescue.donation.entity.DonationStatus;
import com.foodrescue.pickup.service.PickupService;
import com.foodrescue.request.dto.RequestDtos.CreateRequestBody;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RequestServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-01T10:00:00Z");
    private static final Long DONOR = 10L;
    private static final Long RECIPIENT = 20L;

    @Mock RequestRepository requests;
    @Mock DonationInventoryService inventory;
    @Mock UserDirectory userDirectory;
    @Mock PickupService pickups;
    @Mock ApplicationEventPublisher publisher;
    private RequestService service;

    @BeforeEach
    void setUp() {
        service = new RequestService(requests, inventory, userDirectory, pickups, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private DonationView donation(DonationStatus status, Instant expiry) {
        return new DonationView(5L, DONOR, "Rice", "kg", status, new BigDecimal("10"), new BigDecimal("10"),
                expiry, "addr", NOW, expiry);
    }

    private DonationRequest request(RequestStatus status) {
        DonationRequest r = DonationRequest.builder().donationId(5L).recipientId(RECIPIENT)
                .quantityRequested(new BigDecimal("4")).status(status).build();
        r.setId(1L);
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void expiredDonationCannotBeRequested() {
        when(inventory.getForRequest(5L)).thenReturn(donation(DonationStatus.AVAILABLE, NOW.minus(1, ChronoUnit.MINUTES)));
        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(RECIPIENT, 5L, new CreateRequestBody(BigDecimal.ONE, null)));
        assertEquals("DONATION_EXPIRED", ex.getCode());
        verify(requests, never()).save(any());
    }

    @Test
    void cannotRequestMoreThanIsAvailable() {
        when(inventory.getForRequest(5L)).thenReturn(donation(DonationStatus.AVAILABLE, NOW.plus(5, ChronoUnit.HOURS)));
        ApiException ex = assertThrows(ApiException.class,
                () -> service.create(RECIPIENT, 5L, new CreateRequestBody(new BigDecimal("10.01"), null)));
        assertEquals("INSUFFICIENT_QUANTITY", ex.getCode());
    }

    @Test
    void acceptingReservesTheQuantityAndOpensAPickupTask() {
        DonationRequest r = request(RequestStatus.PENDING);
        when(inventory.getForRequest(5L)).thenReturn(donation(DonationStatus.AVAILABLE, NOW.plus(5, ChronoUnit.HOURS)));

        service.accept(DONOR, 1L);

        assertEquals(RequestStatus.ACCEPTED, r.getStatus());
        verify(inventory).reserve(5L, new BigDecimal("4"));
        verify(pickups).createForRequest(1L);
    }

    @Test
    void cancellingAnAcceptedRequestReleasesTheStock() {
        DonationRequest r = request(RequestStatus.ACCEPTED);
        when(inventory.getForRequest(5L)).thenReturn(donation(DonationStatus.AVAILABLE, NOW.plus(5, ChronoUnit.HOURS)));

        service.cancel(RECIPIENT, 1L);

        assertEquals(RequestStatus.CANCELLED, r.getStatus());
        verify(pickups).cancelForRequest(1L);
        verify(inventory).release(5L, new BigDecimal("4"));
    }
}
