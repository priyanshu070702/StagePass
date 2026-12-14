package com.stagepass.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.math.BigDecimal;
import java.time.Instant;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "eventType")
@JsonSubTypes({
    @JsonSubTypes.Type(value = BookingEvent.BookingCreated.class, name = "BOOKING_CREATED"),
    @JsonSubTypes.Type(value = BookingEvent.BookingConfirmed.class, name = "BOOKING_CONFIRMED"),
    @JsonSubTypes.Type(value = BookingEvent.BookingCancelled.class, name = "BOOKING_CANCELLED"),
    @JsonSubTypes.Type(value = BookingEvent.BookingExpired.class, name = "BOOKING_EXPIRED")
})
public sealed interface BookingEvent permits
        BookingEvent.BookingCreated,
        BookingEvent.BookingConfirmed,
        BookingEvent.BookingCancelled,
        BookingEvent.BookingExpired {

    String bookingId();
    String eventId();
    String tierName();
    int quantity();
    Instant occurredAt();

    record BookingCreated(
            String bookingId,
            String eventId,
            String customerEmail,
            String tierName,
            int quantity,
            BigDecimal totalAmount,
            Instant expiresAt,
            Instant occurredAt
    ) implements BookingEvent {}

    record BookingConfirmed(
            String bookingId,
            String eventId,
            String eventTitle,
            String venue,
            String customerEmail,
            String tierName,
            int quantity,
            BigDecimal totalAmount,
            Instant occurredAt
    ) implements BookingEvent {}

    record BookingCancelled(
            String bookingId,
            String eventId,
            String customerEmail,
            String tierName,
            int quantity,
            String reason,
            Instant occurredAt
    ) implements BookingEvent {}

    record BookingExpired(
            String bookingId,
            String eventId,
            String tierName,
            int quantity,
            Instant occurredAt
    ) implements BookingEvent {}
}
