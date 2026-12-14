package com.stagepass.catalog.web.dto;

import com.stagepass.catalog.domain.TicketTier;

import java.time.Instant;
import java.util.List;

public record EventAvailability(
        String eventId,
        String title,
        String venue,
        List<TicketTier> tiers,
        Instant updatedAt
) {}
