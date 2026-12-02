package com.foodrescue.request.repository;

import com.foodrescue.request.entity.DonationRequest;
import com.foodrescue.request.entity.RequestStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequestRepository extends JpaRepository<DonationRequest, Long> {

    // Lock requests for the same donation in a consistent order. Two final deliveries
    // must not both see the other request as still ACCEPTED and skip completion.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from DonationRequest r where r.donationId = "
            + "(select target.donationId from DonationRequest target where target.id = :id) order by r.id")
    List<DonationRequest> findDistributionForUpdate(@Param("id") Long id);

    default Optional<DonationRequest> findByIdForUpdate(Long id) {
        return findDistributionForUpdate(id).stream().filter(request -> request.getId().equals(id)).findFirst();
    }

    List<DonationRequest> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);

    List<DonationRequest> findByDonationIdOrderByCreatedAtDesc(Long donationId);

    boolean existsByDonationIdAndRecipientIdAndStatusIn(Long donationId, Long recipientId, Collection<RequestStatus> statuses);

    long countByDonationIdAndStatus(Long donationId, RequestStatus status);

    @Query("select distinct r.recipientId from DonationRequest r where r.donationId = :donationId and r.status in :statuses")
    List<Long> findRecipientIdsByDonationAndStatuses(@Param("donationId") Long donationId,
                                                     @Param("statuses") Collection<RequestStatus> statuses);
}
