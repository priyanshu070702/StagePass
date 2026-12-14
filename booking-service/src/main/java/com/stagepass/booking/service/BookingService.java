package com.stagepass.booking.service;

import com.stagepass.booking.client.CatalogClient;
import com.stagepass.booking.domain.Booking;
import com.stagepass.booking.domain.BookingStatus;
import com.stagepass.booking.repository.BookingRepository;
import com.stagepass.booking.web.dto.CreateBookingRequest;
import com.stagepass.events.BookingEvent;
import com.stagepass.events.KafkaTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;
    private final CatalogClient catalogClient;
    private final KafkaTemplate<String, BookingEvent> kafkaTemplate;
    private final Duration holdDuration;

    public BookingService(
            BookingRepository bookingRepository,
            CatalogClient catalogClient,
            KafkaTemplate<String, BookingEvent> kafkaTemplate,
            @Value("${stagepass.booking.hold-duration:PT10M}") Duration holdDuration
    ) {
        this.bookingRepository = bookingRepository;
        this.catalogClient = catalogClient;
        this.kafkaTemplate = kafkaTemplate;
        this.holdDuration = holdDuration;
    }

    public Mono<Booking> createBooking(CreateBookingRequest request) {
        return catalogClient.reserveSeats(request.eventId(), request.tierName(), request.quantity())
                .flatMap(reservation -> {
                    Instant now = Instant.now();
                    Instant expiresAt = now.plus(holdDuration);
                    BigDecimal total = reservation.unitPrice()
                            .multiply(BigDecimal.valueOf(reservation.quantity()));

                    Booking booking = new Booking(
                            UUID.randomUUID().toString(),
                            reservation.eventId(),
                            reservation.eventTitle(),
                            reservation.venue(),
                            request.customerEmail(),
                            reservation.tierName(),
                            reservation.quantity(),
                            total,
                            BookingStatus.PENDING_PAYMENT,
                            expiresAt,
                            now,
                            now
                    );

                    return bookingRepository.save(booking)
                            .onErrorResume(err -> publishEvent(new BookingEvent.BookingExpired(
                                    booking.getId(),
                                    booking.getEventId(),
                                    booking.getTierName(),
                                    booking.getQuantity(),
                                    Instant.now()
                            )).then(Mono.error(err)));
                })
                .flatMap(saved -> publishEvent(new BookingEvent.BookingCreated(
                        saved.getId(),
                        saved.getEventId(),
                        saved.getCustomerEmail(),
                        saved.getTierName(),
                        saved.getQuantity(),
                        saved.getTotalAmount(),
                        saved.getExpiresAt(),
                        Instant.now()
                )).thenReturn(saved));
    }

    public Mono<Booking> confirmBooking(String bookingId) {
        return getBooking(bookingId).flatMap(booking -> {
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                return Mono.just(booking);
            }
            if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
                return Mono.error(new BookingConflictException(
                        "Booking %s cannot be confirmed in status %s".formatted(bookingId, booking.getStatus())));
            }
            if (booking.getExpiresAt().isBefore(Instant.now())) {
                return expireSingleBooking(booking)
                        .then(Mono.error(new BookingConflictException("Booking hold expired: " + bookingId)));
            }

            booking.setStatus(BookingStatus.CONFIRMED);
            booking.setUpdatedAt(Instant.now());

            return bookingRepository.save(booking)
                    .flatMap(saved -> publishEvent(new BookingEvent.BookingConfirmed(
                            saved.getId(),
                            saved.getEventId(),
                            saved.getEventTitle(),
                            saved.getVenue(),
                            saved.getCustomerEmail(),
                            saved.getTierName(),
                            saved.getQuantity(),
                            saved.getTotalAmount(),
                            Instant.now()
                    )).thenReturn(saved));
        });
    }

    public Mono<Booking> cancelBooking(String bookingId, String reason) {
        return getBooking(bookingId).flatMap(booking -> {
            if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.EXPIRED) {
                return Mono.just(booking);
            }

            booking.setStatus(BookingStatus.CANCELLED);
            booking.setUpdatedAt(Instant.now());

            return bookingRepository.save(booking)
                    .flatMap(saved -> publishEvent(new BookingEvent.BookingCancelled(
                            saved.getId(),
                            saved.getEventId(),
                            saved.getCustomerEmail(),
                            saved.getTierName(),
                            saved.getQuantity(),
                            reason != null ? reason : "CUSTOMER_REQUESTED",
                            Instant.now()
                    )).thenReturn(saved));
        });
    }

    public Mono<Booking> getBooking(String bookingId) {
        return bookingRepository.findById(bookingId)
                .switchIfEmpty(Mono.error(new BookingNotFoundException(bookingId)));
    }

    public Flux<Booking> getBookingsByCustomer(String email) {
        return bookingRepository.findByCustomerEmailOrderByCreatedAtDesc(email);
    }

    public Flux<Booking> expireStaleBookings() {
        return bookingRepository.findByStatusAndExpiresAtBefore(BookingStatus.PENDING_PAYMENT, Instant.now())
                .flatMap(this::expireSingleBooking);
    }

    private Mono<Booking> expireSingleBooking(Booking booking) {
        booking.setStatus(BookingStatus.EXPIRED);
        booking.setUpdatedAt(Instant.now());
        return bookingRepository.save(booking)
                .flatMap(saved -> publishEvent(new BookingEvent.BookingExpired(
                        saved.getId(),
                        saved.getEventId(),
                        saved.getTierName(),
                        saved.getQuantity(),
                        Instant.now()
                )).thenReturn(saved))
                .doOnSuccess(b -> log.info("Expired booking hold {}", b.getId()));
    }

    private Mono<Void> publishEvent(BookingEvent event) {
        return Mono.fromFuture(() -> kafkaTemplate.send(KafkaTopics.BOOKING_EVENTS, event.bookingId(), event))
                .doOnError(err -> log.error("Failed to publish {} for booking {}",
                        event.getClass().getSimpleName(), event.bookingId(), err))
                .then();
    }
}
