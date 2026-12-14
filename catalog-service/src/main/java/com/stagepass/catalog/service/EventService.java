package com.stagepass.catalog.service;

import com.stagepass.catalog.domain.Event;
import com.stagepass.catalog.domain.InventoryActivity;
import com.stagepass.catalog.domain.TicketTier;
import com.stagepass.catalog.repository.EventRepository;
import com.stagepass.catalog.repository.InventoryActivityRepository;
import com.stagepass.catalog.web.dto.CreateEventRequest;
import com.stagepass.catalog.web.dto.EventAvailability;
import com.stagepass.catalog.web.dto.ReserveSeatsRequest;
import com.stagepass.catalog.web.dto.ReserveSeatsResponse;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.time.Instant;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final InventoryActivityRepository activityRepository;
    private final ReactiveMongoTemplate mongoTemplate;
    private final Sinks.Many<EventAvailability> availabilitySink =
            Sinks.many().multicast().directBestEffort();

    public EventService(
            EventRepository eventRepository,
            InventoryActivityRepository activityRepository,
            ReactiveMongoTemplate mongoTemplate
    ) {
        this.eventRepository = eventRepository;
        this.activityRepository = activityRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public Mono<Event> createEvent(CreateEventRequest request) {
        var tiers = request.tiers().stream()
                .map(t -> new TicketTier(t.name(), t.price(), t.totalSeats(), t.totalSeats()))
                .toList();
        var event = new Event(null, request.title(), request.venue(), request.eventDate(), tiers, Instant.now());
        return eventRepository.save(event);
    }

    public Flux<Event> listEvents() {
        return eventRepository.findAll();
    }

    public Mono<Event> getEvent(String eventId) {
        return eventRepository.findById(eventId)
                .switchIfEmpty(Mono.error(new EventNotFoundException(eventId)));
    }

    public Mono<ReserveSeatsResponse> reserveSeats(String eventId, ReserveSeatsRequest request) {
        Query query = Query.query(
                Criteria.where("_id").is(eventId)
                        .and("tiers").elemMatch(
                                Criteria.where("name").is(request.tierName())
                                        .and("availableSeats").gte(request.quantity())
                        )
        );
        Update update = new Update().inc("tiers.$.availableSeats", -request.quantity());
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true);

        return mongoTemplate.findAndModify(query, update, options, Event.class)
                .switchIfEmpty(eventRepository.existsById(eventId)
                        .flatMap(exists -> exists
                                ? Mono.error(new InsufficientSeatsException(eventId, request.tierName(), request.quantity()))
                                : Mono.error(new EventNotFoundException(eventId))))
                .flatMap(updated -> recordActivity(eventId, request.tierName(), -request.quantity(), "RESERVED")
                        .thenReturn(updated))
                .doOnNext(updated -> availabilitySink.tryEmitNext(toAvailability(updated)))
                .map(updated -> {
                    TicketTier matched = updated.getTiers().stream()
                            .filter(t -> t.name().equals(request.tierName()))
                            .findFirst()
                            .orElseThrow();
                    return new ReserveSeatsResponse(
                            updated.getId(),
                            updated.getTitle(),
                            updated.getVenue(),
                            matched.name(),
                            request.quantity(),
                            matched.price()
                    );
                });
    }

    public Mono<Void> releaseSeats(String eventId, String tierName, int quantity, String reason) {
        Query query = Query.query(
                Criteria.where("_id").is(eventId)
                        .and("tiers.name").is(tierName)
        );
        Update update = new Update().inc("tiers.$.availableSeats", quantity);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true);

        return mongoTemplate.findAndModify(query, update, options, Event.class)
                .flatMap(updated -> recordActivity(eventId, tierName, quantity, reason)
                        .thenReturn(updated))
                .doOnNext(updated -> availabilitySink.tryEmitNext(toAvailability(updated)))
                .then();
    }

    public Flux<EventAvailability> streamAvailability(String eventId) {
        Mono<EventAvailability> initial = getEvent(eventId).map(this::toAvailability);
        Flux<EventAvailability> updates = availabilitySink.asFlux()
                .filter(update -> update.eventId().equals(eventId));
        return Flux.concat(initial, updates);
    }

    private Mono<InventoryActivity> recordActivity(String eventId, String tierName, int delta, String reason) {
        return activityRepository.save(new InventoryActivity(null, eventId, tierName, delta, reason, Instant.now()));
    }

    private EventAvailability toAvailability(Event event) {
        return new EventAvailability(
                event.getId(),
                event.getTitle(),
                event.getVenue(),
                event.getTiers(),
                Instant.now()
        );
    }
}
