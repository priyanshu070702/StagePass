package com.stagepass.catalog.service;

public class InsufficientSeatsException extends RuntimeException {
    public InsufficientSeatsException(String eventId, String tierName, int requested) {
        super("Not enough seats available for event %s, tier %s (requested %d)".formatted(eventId, tierName, requested));
    }
}
