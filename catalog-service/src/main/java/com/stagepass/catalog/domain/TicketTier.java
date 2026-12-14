package com.stagepass.catalog.domain;

import java.math.BigDecimal;

public record TicketTier(
        String name,
        BigDecimal price,
        int totalSeats,
        int availableSeats
) {}
