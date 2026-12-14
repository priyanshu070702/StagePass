package com.stagepass.catalog.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ReserveSeatsRequest(
        @NotBlank String tierName,
        @Min(1) int quantity
) {}
