package com.foodrescue.request.entity;

import com.foodrescue.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "donation_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DonationRequest extends BaseEntity {

    @Column(name = "donation_id", nullable = false)
    private Long donationId;

    @Column(name = "recipient_id", nullable = false)
    private Long recipientId;

    @Column(name = "quantity_requested", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantityRequested;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status;

    @Column(length = 500)
    private String note;

    public void transitionTo(RequestStatus next) {
        this.status = this.status.requireTransitionTo(next);
    }
}
