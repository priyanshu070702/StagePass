package com.stagepass.booking.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateBookingRequest(
        @NotBlank String eventId,
        @NotBlank @Email String customerEmail,
        @NotBlank String tierName,
        @Min(1) int quantity
) {}
