package com.stagepass.ticket.repository;

import com.stagepass.ticket.domain.IssuedTicket;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Mono;

public interface IssuedTicketRepository extends ReactiveMongoRepository<IssuedTicket, String> {

    Mono<IssuedTicket> findByBookingId(String bookingId);

    Mono<IssuedTicket> findByTicketCode(String ticketCode);
}
