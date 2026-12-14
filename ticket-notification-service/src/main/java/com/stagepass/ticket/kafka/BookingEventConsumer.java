package com.stagepass.ticket.kafka;

import com.stagepass.events.BookingEvent;
import com.stagepass.events.KafkaTopics;
import com.stagepass.ticket.service.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class BookingEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(BookingEventConsumer.class);

    private final TicketService ticketService;

    public BookingEventConsumer(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 2.0)
    )
    @KafkaListener(topics = KafkaTopics.BOOKING_EVENTS, groupId = "${spring.kafka.consumer.group-id}")
    public void onBookingEvent(BookingEvent event) {
        switch (event) {
            case BookingEvent.BookingConfirmed confirmed -> {
                log.info("Issuing ticket for confirmed booking {}", confirmed.bookingId());
                ticketService.issueTicket(confirmed).block(Duration.ofSeconds(10));
            }
            case BookingEvent.BookingCancelled cancelled -> {
                log.info("Voiding ticket if present for cancelled booking {}", cancelled.bookingId());
                ticketService.voidTicket(cancelled).block(Duration.ofSeconds(10));
            }
            default -> log.debug("Ignoring event {} for booking {}", event.getClass().getSimpleName(), event.bookingId());
        }
    }

    @DltHandler
    public void handleDlt(BookingEvent event, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        log.error("Booking event routed to DLT [{}]: bookingId={}, type={}",
                topic, event.bookingId(), event.getClass().getSimpleName());
    }
}
