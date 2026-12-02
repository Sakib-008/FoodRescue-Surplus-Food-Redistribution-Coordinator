package com.foodrescue.request.service;

import com.foodrescue.common.exception.ApiException;
import com.foodrescue.contract.DonationInventoryService;
import com.foodrescue.contract.DonationView;
import com.foodrescue.contract.UserDirectory;
import com.foodrescue.contract.event.RequestDecidedEvent;
import com.foodrescue.contract.event.RequestDecidedEvent.Decision;
import com.foodrescue.contract.event.RequestSubmittedEvent;
import com.foodrescue.donation.entity.DonationStatus;
import com.foodrescue.pickup.service.PickupService;
import com.foodrescue.request.dto.RequestDtos.CreateRequestBody;
import com.foodrescue.request.dto.RequestDtos.RequestResponse;
import com.foodrescue.request.entity.DonationRequest;
import com.foodrescue.request.entity.RequestStatus;
import com.foodrescue.request.repository.RequestRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RequestService {

    private static final Set<RequestStatus> REMOVABLE =
            EnumSet.of(RequestStatus.PENDING, RequestStatus.REJECTED, RequestStatus.CANCELLED);

    private final RequestRepository requests;
    private final DonationInventoryService inventory;   // Member 2 contract
    private final UserDirectory userDirectory;          // Member 1 contract
    private final PickupService pickups;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    @Transactional
    public RequestResponse create(Long recipientId, Long donationId, CreateRequestBody body) {
        DonationView donation = inventory.getForRequest(donationId);
        requireRequestable(donation, body.quantity());
        if (requests.existsByDonationIdAndRecipientIdAndStatusIn(donationId, recipientId,
                List.of(RequestStatus.PENDING, RequestStatus.ACCEPTED))) {
            throw ApiException.conflict("DUPLICATE_REQUEST", "You already have an active request for this donation");
        }
        DonationRequest request = requests.save(DonationRequest.builder()
                .donationId(donationId).recipientId(recipientId)
                .quantityRequested(body.quantity()).note(body.note())
                .status(RequestStatus.PENDING).build());
        publisher.publishEvent(new RequestSubmittedEvent(request.getId(), donationId, donation.donorId(),
                recipientId, donation.foodName()));
        return toResponse(request);
    }

    /**
     * Accepting reserves the quantity under a row lock (DonationInventoryService.reserve) in the same
     * transaction, so accepted quantities can never exceed what the donation has available.
     */
    @Transactional
    public RequestResponse accept(Long donorId, Long requestId) {
        DonationRequest request = lock(requestId);
        DonationView donation = inventory.getForRequest(request.getDonationId());
        requireDonor(donation, donorId);
        request.transitionTo(RequestStatus.ACCEPTED);
        // inventory.reserve(request.getDonationId(), request.getQuantityRequested());
        pickups.createForRequest(request.getId());
        requests.save(request);
        publisher.publishEvent(new RequestDecidedEvent(requestId, donation.id(), donorId, request.getRecipientId(),
                donation.foodName(), Decision.ACCEPTED));
        return toResponse(request);
    }

    @Transactional
    public RequestResponse reject(Long donorId, Long requestId) {
        DonationRequest request = lock(requestId);
        DonationView donation = inventory.getForRequest(request.getDonationId());
        requireDonor(donation, donorId);
        request.transitionTo(RequestStatus.REJECTED);
        requests.save(request);
        publisher.publishEvent(new RequestDecidedEvent(requestId, donation.id(), donorId, request.getRecipientId(),
                donation.foodName(), Decision.REJECTED));
        return toResponse(request);
    }

    /** Recipient may cancel while PENDING, or while ACCEPTED as long as the food has not been picked up yet. */
    @Transactional
    public RequestResponse cancel(Long recipientId, Long requestId) {
        DonationRequest request = lock(requestId);
        if (!request.getRecipientId().equals(recipientId)) {
            throw ApiException.forbidden("You can only cancel your own requests");
        }
        boolean wasAccepted = request.getStatus() == RequestStatus.ACCEPTED;
        request.transitionTo(RequestStatus.CANCELLED);
        if (wasAccepted) {
            pickups.cancelForRequest(requestId);   // 409 PICKUP_IN_PROGRESS once collected
            inventory.release(request.getDonationId(), request.getQuantityRequested());
        }
        requests.save(request);
        DonationView donation = inventory.getForRequest(request.getDonationId());
        publisher.publishEvent(new RequestDecidedEvent(requestId, donation.id(), donation.donorId(), recipientId,
                donation.foodName(), Decision.CANCELLED));
        return toResponse(request);
    }

    @Transactional(readOnly = true)
    public List<RequestResponse> mine(Long recipientId) {
        return toResponses(requests.findByRecipientIdOrderByCreatedAtDesc(recipientId));
    }

    @Transactional(readOnly = true)
    public List<RequestResponse> forDonation(Long donorId, Long donationId) {
        requireDonor(inventory.getForRequest(donationId), donorId);
        return toResponses(requests.findByDonationIdOrderByCreatedAtDesc(donationId));
    }

    /** A party of the request (the recipient or the donor of the donation) or an administrator may read it. */
    @Transactional(readOnly = true)
    public RequestResponse get(Long userId, boolean isAdmin, Long requestId) {
        DonationRequest request = requests.findById(requestId).orElseThrow(() -> ApiException.notFound("Request"));
        Long donorId = inventory.getForRequest(request.getDonationId()).donorId();
        if (!isAdmin && !userId.equals(request.getRecipientId()) && !userId.equals(donorId)) {
            throw ApiException.forbidden("You are not a party of this request");
        }
        return toResponse(request);
    }

    /** While a request is still PENDING the recipient may change the quantity or the note. */
    @Transactional
    public RequestResponse update(Long recipientId, Long requestId, CreateRequestBody body) {
        DonationRequest request = lock(requestId);
        requireRecipient(request, recipientId);
        if (request.getStatus() != RequestStatus.PENDING) {
            throw ApiException.conflict("REQUEST_NOT_EDITABLE", "Only pending requests can be changed");
        }
        requireRequestable(inventory.getForRequest(request.getDonationId()), body.quantity());
        request.setQuantityRequested(body.quantity());
        request.setNote(body.note());
        requests.save(request);
        return toResponse(request);
    }

    /**
     * Removes a request the recipient no longer wants to see: PENDING (withdrawn before the donor decided),
     * REJECTED or CANCELLED. ACCEPTED and COMPLETED requests are part of the distribution record
     * (pickup task, reports) and can only be cancelled, never deleted.
     */
    @Transactional
    public void delete(Long recipientId, Long requestId) {
        DonationRequest request = lock(requestId);
        requireRecipient(request, recipientId);
        if (!REMOVABLE.contains(request.getStatus())) {
            throw ApiException.conflict("REQUEST_NOT_REMOVABLE",
                    "A " + request.getStatus() + " request is part of the distribution record and cannot be deleted");
        }
        pickups.removeCancelledForRequest(requestId);
        requests.delete(request);
    }

    private void requireRequestable(DonationView donation, BigDecimal quantity) {
        if (donation.status() == DonationStatus.EXPIRED || !donation.expiryAt().isAfter(clock.instant())) {
            throw ApiException.conflict("DONATION_EXPIRED", "This donation has expired and can no longer be requested");
        }
        if (donation.status() != DonationStatus.AVAILABLE) {
            throw ApiException.conflict("DONATION_UNAVAILABLE", "This donation is " + donation.status());
        }
        if (quantity.compareTo(donation.quantityAvailable()) > 0) {
            throw ApiException.conflict("INSUFFICIENT_QUANTITY",
                    "Only " + donation.quantityAvailable() + " " + donation.unit() + " available");
        }
    }

    private void requireRecipient(DonationRequest request, Long recipientId) {
        if (!request.getRecipientId().equals(recipientId)) {
            throw ApiException.forbidden("You can only manage your own requests");
        }
    }

    private DonationRequest lock(Long id) {
        return requests.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("Request"));
    }

    private void requireDonor(DonationView donation, Long donorId) {
        if (!donation.donorId().equals(donorId)) {
            throw ApiException.forbidden("Only the donor of this donation can do that");
        }
    }

    private RequestResponse toResponse(DonationRequest r) {
        return toResponses(List.of(r)).get(0);
    }

    private List<RequestResponse> toResponses(List<DonationRequest> list) {
        Set<Long> donationIds = list.stream().map(DonationRequest::getDonationId).collect(Collectors.toSet());
        Set<Long> recipientIds = list.stream().map(DonationRequest::getRecipientId).collect(Collectors.toSet());
        Map<Long, DonationView> views = inventory.getViews(donationIds);
        Map<Long, String> names = userDirectory.displayNames(recipientIds);
        return list.stream().map(r -> {
            DonationView v = views.get(r.getDonationId());
            return new RequestResponse(r.getId(), r.getDonationId(), v == null ? null : v.foodName(),
                    v == null ? null : v.unit(), v == null ? null : v.donorId(), r.getRecipientId(),
                    names.get(r.getRecipientId()), r.getQuantityRequested(), r.getStatus(), r.getNote(),
                    r.getCreatedAt());
        }).toList();
    }
}
