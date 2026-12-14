package com.stagepass.booking;

import com.stagepass.booking.client.CatalogClient;
import com.stagepass.booking.domain.Booking;
import com.stagepass.booking.domain.BookingStatus;
import com.stagepass.booking.repository.BookingRepository;
import com.stagepass.booking.service.BookingConflictException;
import com.stagepass.booking.service.BookingService;
import com.stagepass.booking.web.dto.CreateBookingRequest;
import com.stagepass.events.BookingEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private CatalogClient catalogClient;
    @Mock
    private KafkaTemplate<String, BookingEvent> kafkaTemplate;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(bookingRepository, catalogClient, kafkaTemplate, Duration.ofMinutes(10));
    }

    @Test
    void createBookingReservesSeatsAndPublishesCreatedEvent() {
        var reservation = new CatalogClient.ReservationResult(
                "evt-1", "Rock Fest", "Arena", "VIP", 2, new BigDecimal("120.00")
        );
        when(catalogClient.reserveSeats("evt-1", "VIP", 2)).thenReturn(Mono.just(reservation));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        CompletableFuture<SendResult<String, BookingEvent>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));
        when(kafkaTemplate.send(anyString(), anyString(), any(BookingEvent.class))).thenReturn(future);

        StepVerifier.create(bookingService.createBooking(new CreateBookingRequest("evt-1", "a@b.com", "VIP", 2)))
                .expectNextMatches(booking ->
                        booking.getStatus() == BookingStatus.PENDING_PAYMENT &&
                        booking.getTotalAmount().compareTo(new BigDecimal("240.00")) == 0)
                .verifyComplete();

        verify(kafkaTemplate).send(anyString(), anyString(), any(BookingEvent.BookingCreated.class));
    }

    @Test
    void confirmExpiredBookingTransitionsToExpiredAndThrowsConflict() {
        Booking expiredHold = new Booking(
                "bk-1", "evt-1", "Rock Fest", "Arena", "a@b.com", "VIP", 1,
                new BigDecimal("120.00"), BookingStatus.PENDING_PAYMENT,
                Instant.now().minusSeconds(60), Instant.now().minusSeconds(660), Instant.now().minusSeconds(660)
        );
        when(bookingRepository.findById("bk-1")).thenReturn(Mono.just(expiredHold));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        CompletableFuture<SendResult<String, BookingEvent>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));
        when(kafkaTemplate.send(anyString(), anyString(), any(BookingEvent.class))).thenReturn(future);

        StepVerifier.create(bookingService.confirmBooking("bk-1"))
                .expectError(BookingConflictException.class)
                .verify();

        verify(kafkaTemplate).send(anyString(), anyString(), any(BookingEvent.BookingExpired.class));
    }
}
