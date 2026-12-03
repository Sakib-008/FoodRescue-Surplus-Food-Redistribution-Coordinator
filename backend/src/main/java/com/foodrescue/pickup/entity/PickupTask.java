package com.foodrescue.pickup.entity;

import com.foodrescue.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "pickup_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PickupTask extends BaseEntity {

    @Column(name = "request_id", nullable = false, unique = true)
    private Long requestId;

    @Column(name = "volunteer_id")
    private Long volunteerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PickupStatus status;

    @Column(name = "collected_at")
    private Instant collectedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    public void transitionTo(PickupStatus next) {
        this.status = this.status.requireTransitionTo(next);
    }
}
