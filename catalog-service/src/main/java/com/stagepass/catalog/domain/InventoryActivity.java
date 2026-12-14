package com.stagepass.catalog.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "inventory_activities")
public record InventoryActivity(
        @Id String id,
        String eventId,
        String tierName,
        int delta,
        String reason,
        @Indexed(expireAfter = "7d") Instant createdAt
) {}
