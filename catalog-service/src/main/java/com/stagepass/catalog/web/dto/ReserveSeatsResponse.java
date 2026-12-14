package com.stagepass.catalog.web.dto;

import java.math.BigDecimal;

public record ReserveSeatsResponse(
        String eventId,
        String eventTitle,
        String venue,
        String tierName,
        int quantity,
        BigDecimal unitPrice
) {}
