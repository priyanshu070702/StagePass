package com.stagepass.catalog.web;

import com.stagepass.catalog.domain.Event;
import com.stagepass.catalog.service.EventService;
import com.stagepass.catalog.web.dto.CreateEventRequest;
import com.stagepass.catalog.web.dto.EventAvailability;
import com.stagepass.catalog.web.dto.ReserveSeatsRequest;
import com.stagepass.catalog.web.dto.ReserveSeatsResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Event> createEvent(@Valid @RequestBody CreateEventRequest request) {
        return eventService.createEvent(request);
    }

    @GetMapping
    public Flux<Event> listEvents() {
        return eventService.listEvents();
    }

    @GetMapping("/{eventId}")
    public Mono<Event> getEvent(@PathVariable String eventId) {
        return eventService.getEvent(eventId);
    }

    @PostMapping("/{eventId}/reserve")
    public Mono<ReserveSeatsResponse> reserveSeats(
            @PathVariable String eventId,
            @Valid @RequestBody ReserveSeatsRequest request
    ) {
        return eventService.reserveSeats(eventId, request);
    }

    @GetMapping(path = "/{eventId}/availability/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<EventAvailability>> streamAvailability(@PathVariable String eventId) {
        return eventService.streamAvailability(eventId)
                .map(availability -> ServerSentEvent.<EventAvailability>builder()
                        .event("availability")
                        .data(availability)
                        .build());
    }
}
