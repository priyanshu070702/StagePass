package com.stagepass.catalog.kafka;

import com.stagepass.catalog.service.EventService;
import com.stagepass.events.BookingEvent;
import com.stagepass.events.KafkaTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class CatalogEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(CatalogEventConsumer.class);

    private final EventService eventService;

    public CatalogEventConsumer(EventService eventService) {
        this.eventService = eventService;
    }

    @KafkaListener(topics = KafkaTopics.BOOKING_EVENTS, groupId = "${spring.kafka.consumer.group-id}")
    public void onBookingEvent(BookingEvent event) {
        switch (event) {
            case BookingEvent.BookingCancelled cancelled -> {
                log.info("Releasing {} seats for cancelled booking {}", cancelled.quantity(), cancelled.bookingId());
                eventService.releaseSeats(
                        cancelled.eventId(),
                        cancelled.tierName(),
                        cancelled.quantity(),
                        "CANCELLED:" + cancelled.bookingId()
                ).block(Duration.ofSeconds(5));
            }
            case BookingEvent.BookingExpired expired -> {
                log.info("Releasing {} seats for expired booking {}", expired.quantity(), expired.bookingId());
                eventService.releaseSeats(
                        expired.eventId(),
                        expired.tierName(),
                        expired.quantity(),
                        "EXPIRED:" + expired.bookingId()
                ).block(Duration.ofSeconds(5));
            }
            default -> log.debug("Ignoring event {} for booking {}", event.getClass().getSimpleName(), event.bookingId());
        }
    }
}
