package com.foodrescue.request.dto;

import com.foodrescue.request.entity.RequestStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public final class RequestDtos {
    private RequestDtos() { }

    public record CreateRequestBody(
            @NotNull @DecimalMin(value = "0.01", message = "must be greater than 0") @Digits(integer = 10, fraction = 2) BigDecimal quantity,
            @Size(max = 500) String note) { }

    public record RequestResponse(Long id, Long donationId, String foodName, String unit, Long donorId,
                                  Long recipientId, String recipientName, BigDecimal quantityRequested,
                                  RequestStatus status, String note, Instant createdAt) { }
}
