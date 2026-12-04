package com.foodrescue.pickup.service;

import com.foodrescue.common.exception.ApiException;
import com.foodrescue.contract.DonationInventoryService;
import com.foodrescue.contract.DonationView;
import com.foodrescue.contract.event.PickupAssignedEvent;
import com.foodrescue.contract.event.PickupDeliveredEvent;
import com.foodrescue.pickup.dto.PickupDtos.PickupResponse;
import com.foodrescue.pickup.entity.PickupStatus;
import com.foodrescue.pickup.entity.PickupTask;
import com.foodrescue.pickup.repository.PickupTaskRepository;
import com.foodrescue.request.entity.DonationRequest;
import com.foodrescue.request.entity.RequestStatus;
import com.foodrescue.request.repository.RequestRepository;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PickupService {

    private final PickupTaskRepository tasks;
    private final RequestRepository requests;
    private final DonationInventoryService inventory;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    /** Called by RequestService when a donor accepts a request. */
    @Transactional
    public PickupTask createForRequest(Long requestId) {
        return tasks.save(PickupTask.builder().requestId(requestId).status(PickupStatus.OPEN).build());
    }

    /** Called by RequestService when an accepted request is cancelled. */
    @Transactional
    public void cancelForRequest(Long requestId) {
        tasks.findByRequestIdForUpdate(requestId).ifPresent(task -> {
            if (task.getStatus() == PickupStatus.PICKED_UP || task.getStatus() == PickupStatus.DELIVERED) {
                throw ApiException.conflict("PICKUP_IN_PROGRESS",
                        "The food has already been collected, so this request can no longer be cancelled");
            }
            if (task.getStatus() != PickupStatus.CANCELLED) {
                task.transitionTo(PickupStatus.CANCELLED);
                tasks.save(task);
            }
        });
    }

    @Transactional
    public void removeCancelledForRequest(Long requestId) {
        tasks.findByRequestIdForUpdate(requestId).ifPresent(task -> {
            if (task.getStatus() != PickupStatus.CANCELLED) {
                throw ApiException.conflict("PICKUP_IN_PROGRESS", "Only a cancelled pickup can be removed");
            }
            tasks.delete(task);
            tasks.flush(); // Remove the child row before its request (foreign key).
        });
    }

    @Transactional(readOnly = true)
    public List<PickupResponse> open() {
        return toResponses(tasks.findByStatusOrderByCreatedAtAsc(PickupStatus.OPEN));
    }

    @Transactional(readOnly = true)
    public List<PickupResponse> mine(Long volunteerId) {
        return toResponses(tasks.findByVolunteerIdOrderByCreatedAtDesc(volunteerId));
    }

    @Transactional
    public PickupResponse accept(Long volunteerId, Long taskId) {
        PickupTask task = lock(taskId);
        task.transitionTo(PickupStatus.ASSIGNED);   // 409 if another volunteer already took it
        task.setVolunteerId(volunteerId);
        tasks.save(task);
        DonationRequest request = requests.findById(task.getRequestId()).orElseThrow(() -> ApiException.notFound("Request"));
        DonationView donation = inventory.getForRequest(request.getDonationId());
        publisher.publishEvent(new PickupAssignedEvent(taskId, request.getId(), volunteerId, donation.donorId(),
                request.getRecipientId(), donation.foodName()));
        return toResponse(task);
    }

    @Transactional
    public PickupResponse decline(Long volunteerId, Long taskId) {
        PickupTask task = lockOwned(volunteerId, taskId);
        task.transitionTo(PickupStatus.OPEN);
        task.setVolunteerId(null);
        tasks.save(task);
        return toResponse(task);
    }

    @Transactional
    public PickupResponse markPickedUp(Long volunteerId, Long taskId) {
        PickupTask task = lockOwned(volunteerId, taskId);
        task.transitionTo(PickupStatus.PICKED_UP);
        task.setCollectedAt(clock.instant());
        tasks.save(task);
        return toResponse(task);
    }

    @Transactional
    public PickupResponse markDelivered(Long volunteerId, Long taskId) {
        Long requestId = tasks.findRequestIdByTaskId(taskId)
                .orElseThrow(() -> ApiException.notFound("Pickup task"));
        // Match cancellation's lock order: donation requests first, then pickup.
        DonationRequest request = requests.findByIdForUpdate(requestId)
                .orElseThrow(() -> ApiException.notFound("Request"));
        PickupTask task = lockOwned(volunteerId, taskId);
        task.transitionTo(PickupStatus.DELIVERED);
        task.setDeliveredAt(clock.instant());
        tasks.save(task);

        request.transitionTo(RequestStatus.COMPLETED);
        requests.saveAndFlush(request);

        DonationView donation = inventory.getForRequest(request.getDonationId());
        long stillAccepted = requests.countByDonationIdAndStatus(request.getDonationId(), RequestStatus.ACCEPTED);
        if (stillAccepted == 0 && donation.quantityAvailable().signum() == 0) {
            inventory.markCompleted(request.getDonationId());
        }
        publisher.publishEvent(new PickupDeliveredEvent(taskId, request.getId(), volunteerId, donation.donorId(),
                request.getRecipientId(), donation.foodName()));
        return toResponse(task);
    }

    private PickupTask lock(Long taskId) {
        return tasks.findByIdForUpdate(taskId).orElseThrow(() -> ApiException.notFound("Pickup task"));
    }

    private PickupTask lockOwned(Long volunteerId, Long taskId) {
        PickupTask task = lock(taskId);
        if (!volunteerId.equals(task.getVolunteerId())) {
            throw ApiException.forbidden("This pickup is not assigned to you");
        }
        return task;
    }

    private PickupResponse toResponse(PickupTask task) {
        return toResponses(List.of(task)).get(0);
    }

    private List<PickupResponse> toResponses(List<PickupTask> list) {
        Set<Long> requestIds = list.stream().map(PickupTask::getRequestId).collect(Collectors.toSet());
        Map<Long, DonationRequest> reqs = requests.findAllById(requestIds).stream()
                .collect(Collectors.toMap(DonationRequest::getId, Function.identity()));
        Set<Long> donationIds = reqs.values().stream().map(DonationRequest::getDonationId).collect(Collectors.toSet());
        Map<Long, DonationView> views = inventory.getViews(donationIds);
        return list.stream().map(t -> {
            DonationRequest r = reqs.get(t.getRequestId());
            DonationView v = r == null ? null : views.get(r.getDonationId());
            return new PickupResponse(t.getId(), t.getRequestId(), r == null ? null : r.getDonationId(),
                    v == null ? null : v.foodName(), v == null ? null : v.unit(),
                    r == null ? null : r.getQuantityRequested(), v == null ? null : v.pickupAddress(),
                    v == null ? null : v.pickupFrom(), v == null ? null : v.pickupTo(), t.getStatus(),
                    t.getVolunteerId(), t.getCollectedAt(), t.getDeliveredAt());
        }).toList();
    }
}
