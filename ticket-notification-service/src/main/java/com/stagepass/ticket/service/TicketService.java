package com.stagepass.ticket.service;

import com.stagepass.events.BookingEvent;
import com.stagepass.ticket.domain.IssuedTicket;
import com.stagepass.ticket.repository.IssuedTicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

@Service
public class TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketService.class);

    private final IssuedTicketRepository ticketRepository;
    private final JavaMailSender mailSender;

    public TicketService(IssuedTicketRepository ticketRepository, JavaMailSender mailSender) {
        this.ticketRepository = ticketRepository;
        this.mailSender = mailSender;
    }

    public Mono<IssuedTicket> issueTicket(BookingEvent.BookingConfirmed event) {
        return ticketRepository.findByBookingId(event.bookingId())
                .switchIfEmpty(Mono.defer(() -> {
                    String ticketCode = "SP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                    String rawQr = "%s|%s|%s|%d".formatted(ticketCode, event.eventId(), event.tierName(), event.quantity());
                    String qrPayload = Base64.getEncoder().encodeToString(rawQr.getBytes(StandardCharsets.UTF_8));

                    IssuedTicket ticket = new IssuedTicket(
                            null,
                            event.bookingId(),
                            ticketCode,
                            event.eventId(),
                            event.eventTitle(),
                            event.venue(),
                            event.customerEmail(),
                            event.tierName(),
                            event.quantity(),
                            qrPayload,
                            IssuedTicket.Status.ACTIVE,
                            event.occurredAt()
                    );
                    return ticketRepository.save(ticket)
                            .flatMap(saved -> sendConfirmationEmail(saved).thenReturn(saved));
                }));
    }

    public Mono<Void> voidTicket(BookingEvent.BookingCancelled event) {
        return ticketRepository.findByBookingId(event.bookingId())
                .flatMap(ticket -> {
                    if (ticket.getStatus() == IssuedTicket.Status.VOIDED) {
                        return Mono.just(ticket);
                    }
                    ticket.setStatus(IssuedTicket.Status.VOIDED);
                    return ticketRepository.save(ticket)
                            .flatMap(saved -> sendCancellationEmail(saved, event.reason()).thenReturn(saved));
                })
                .then();
    }

    public Mono<IssuedTicket> getByBookingId(String bookingId) {
        return ticketRepository.findByBookingId(bookingId);
    }

    public Mono<IssuedTicket> getByTicketCode(String ticketCode) {
        return ticketRepository.findByTicketCode(ticketCode);
    }

    private Mono<Void> sendConfirmationEmail(IssuedTicket ticket) {
        return Mono.fromRunnable(() -> {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("tickets@stagepass.local");
            message.setTo(ticket.getCustomerEmail());
            message.setSubject("Your StagePass Tickets: " + ticket.getEventTitle());
            message.setText("""
                    Booking Confirmed!
                    Event: %s
                    Venue: %s
                    Tier: %s x %d
                    Ticket Code: %s
                    QR Payload: %s
                    """.formatted(
                    ticket.getEventTitle(),
                    ticket.getVenue(),
                    ticket.getTierName(),
                    ticket.getQuantity(),
                    ticket.getTicketCode(),
                    ticket.getQrPayload()
            ));
            mailSender.send(message);
            log.info("Sent ticket {} confirmation email to {}", ticket.getTicketCode(), ticket.getCustomerEmail());
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    private Mono<Void> sendCancellationEmail(IssuedTicket ticket, String reason) {
        return Mono.fromRunnable(() -> {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("tickets@stagepass.local");
            message.setTo(ticket.getCustomerEmail());
            message.setSubject("StagePass Ticket Voided: " + ticket.getEventTitle());
            message.setText("""
                    Your ticket %s for %s has been voided.
                    Reason: %s
                    """.formatted(ticket.getTicketCode(), ticket.getEventTitle(), reason));
            mailSender.send(message);
            log.info("Sent void notification for ticket {} to {}", ticket.getTicketCode(), ticket.getCustomerEmail());
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }
}
