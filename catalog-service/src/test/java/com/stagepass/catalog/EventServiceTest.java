package com.stagepass.catalog;

import com.stagepass.catalog.domain.Event;
import com.stagepass.catalog.domain.TicketTier;
import com.stagepass.catalog.repository.EventRepository;
import com.stagepass.catalog.repository.InventoryActivityRepository;
import com.stagepass.catalog.service.EventNotFoundException;
import com.stagepass.catalog.service.EventService;
import com.stagepass.catalog.service.InsufficientSeatsException;
import com.stagepass.catalog.web.dto.ReserveSeatsRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;
    @Mock
    private InventoryActivityRepository activityRepository;
    @Mock
    private ReactiveMongoTemplate mongoTemplate;

    private EventService eventService;

    @BeforeEach
    void setUp() {
        eventService = new EventService(eventRepository, activityRepository, mongoTemplate);
    }

    @Test
    void reserveSeatsFailsWithInsufficientSeatsWhenEventExists() {
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Event.class)))
                .thenReturn(Mono.empty());
        when(eventRepository.existsById("evt-1")).thenReturn(Mono.just(true));

        StepVerifier.create(eventService.reserveSeats("evt-1", new ReserveSeatsRequest("VIP", 5)))
                .expectError(InsufficientSeatsException.class)
                .verify();
    }

    @Test
    void reserveSeatsFailsWithNotFoundWhenEventMissing() {
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Event.class)))
                .thenReturn(Mono.empty());
        when(eventRepository.existsById("missing")).thenReturn(Mono.just(false));

        StepVerifier.create(eventService.reserveSeats("missing", new ReserveSeatsRequest("VIP", 2)))
                .expectError(EventNotFoundException.class)
                .verify();
    }

    @Test
    void reserveSeatsStreamsLiveAvailabilityUpdate() {
        Event current = new Event(
                "evt-1", "Jazz Night", "Blue Note", Instant.now().plusSeconds(3600),
                List.of(new TicketTier("GA", new BigDecimal("50.00"), 100, 100)),
                Instant.now()
        );
        Event updated = new Event(
                "evt-1", "Jazz Night", "Blue Note", current.getEventDate(),
                List.of(new TicketTier("GA", new BigDecimal("50.00"), 100, 98)),
                Instant.now()
        );

        when(eventRepository.findById("evt-1")).thenReturn(Mono.just(current));
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Event.class)))
                .thenReturn(Mono.just(updated));
        when(eventRepository.existsById("evt-1")).thenReturn(Mono.just(true));
        when(activityRepository.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(eventService.streamAvailability("evt-1").take(2))
                .expectNextMatches(avail -> avail.tiers().getFirst().availableSeats() == 100)
                .then(() -> eventService.reserveSeats("evt-1", new ReserveSeatsRequest("GA", 2)).block())
                .expectNextMatches(avail -> avail.tiers().getFirst().availableSeats() == 98)
                .verifyComplete();
    }
}
