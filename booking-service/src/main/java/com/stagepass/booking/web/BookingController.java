package com.stagepass.booking.web;

import com.stagepass.booking.domain.Booking;
import com.stagepass.booking.service.BookingService;
import com.stagepass.booking.web.dto.CreateBookingRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Booking> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.createBooking(request);
    }

    @PostMapping("/{bookingId}/confirm")
    public Mono<Booking> confirmBooking(@PathVariable String bookingId) {
        return bookingService.confirmBooking(bookingId);
    }

    @PostMapping("/{bookingId}/cancel")
    public Mono<Booking> cancelBooking(
            @PathVariable String bookingId,
            @RequestParam(required = false) String reason
    ) {
        return bookingService.cancelBooking(bookingId, reason);
    }

    @GetMapping("/{bookingId}")
    public Mono<Booking> getBooking(@PathVariable String bookingId) {
        return bookingService.getBooking(bookingId);
    }

    @GetMapping
    public Flux<Booking> getBookingsByCustomer(@RequestParam String email) {
        return bookingService.getBookingsByCustomer(email);
    }
}
