package com.foodrescue.pickup.repository;

import com.foodrescue.pickup.entity.PickupStatus;
import com.foodrescue.pickup.entity.PickupTask;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PickupTaskRepository extends JpaRepository<PickupTask, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PickupTask t where t.id = :id")
    Optional<PickupTask> findByIdForUpdate(@Param("id") Long id);

    Optional<PickupTask> findByRequestId(Long requestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PickupTask t where t.requestId = :requestId")
    Optional<PickupTask> findByRequestIdForUpdate(@Param("requestId") Long requestId);

    @Query("select t.requestId from PickupTask t where t.id = :id")
    Optional<Long> findRequestIdByTaskId(@Param("id") Long id);

    List<PickupTask> findByStatusOrderByCreatedAtAsc(PickupStatus status);

    List<PickupTask> findByVolunteerIdOrderByCreatedAtDesc(Long volunteerId);
}
