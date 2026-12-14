package com.stagepass.ticket.web;

import com.stagepass.ticket.domain.IssuedTicket;
import com.stagepass.ticket.service.TicketService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/booking/{bookingId}")
    public Mono<IssuedTicket> getByBooking(@PathVariable String bookingId) {
        return ticketService.getByBookingId(bookingId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found")));
    }

    @GetMapping("/{ticketCode}")
    public Mono<IssuedTicket> getByTicketCode(@PathVariable String ticketCode) {
        return ticketService.getByTicketCode(ticketCode)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found")));
    }
}
