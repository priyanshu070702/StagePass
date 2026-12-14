package com.stagepass.catalog.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CreateEventRequest(
        @NotBlank String title,
        @NotBlank String venue,
        @NotNull @Future Instant eventDate,
        @NotEmpty List<@Valid TierRequest> tiers
) {
    public record TierRequest(
            @NotBlank String name,
            @NotNull @Positive BigDecimal price,
            @Min(1) int totalSeats
    ) {}
}
