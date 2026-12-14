package com.stagepass.ticket;

import com.stagepass.events.BookingEvent;
import com.stagepass.ticket.domain.IssuedTicket;
import com.stagepass.ticket.repository.IssuedTicketRepository;
import com.stagepass.ticket.service.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private IssuedTicketRepository ticketRepository;
    @Mock
    private JavaMailSender mailSender;

    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        ticketService = new TicketService(ticketRepository, mailSender);
    }

    @Test
    void issueTicketIsIdempotentWhenBookingAlreadyIssued() {
        IssuedTicket existing = new IssuedTicket(
                "id-1", "bk-1", "SP-ABCD1234", "evt-1", "Jazz Night", "Blue Note",
                "a@b.com", "VIP", 2, "cXI=", IssuedTicket.Status.ACTIVE, Instant.now()
        );
        when(ticketRepository.findByBookingId("bk-1")).thenReturn(Mono.just(existing));

        var event = new BookingEvent.BookingConfirmed(
                "bk-1", "evt-1", "Jazz Night", "Blue Note", "a@b.com", "VIP", 2,
                new BigDecimal("200.00"), Instant.now()
        );

        StepVerifier.create(ticketService.issueTicket(event))
                .expectNext(existing)
                .verifyComplete();

        verify(ticketRepository, never()).save(any());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void issueTicketSavesAndSendsEmailWhenNew() {
        when(ticketRepository.findByBookingId("bk-2")).thenReturn(Mono.empty());
        when(ticketRepository.save(any(IssuedTicket.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        var event = new BookingEvent.BookingConfirmed(
                "bk-2", "evt-1", "Jazz Night", "Blue Note", "a@b.com", "VIP", 2,
                new BigDecimal("200.00"), Instant.now()
        );

        StepVerifier.create(ticketService.issueTicket(event))
                .expectNextMatches(t -> t.getTicketCode().startsWith("SP-") && t.getStatus() == IssuedTicket.Status.ACTIVE)
                .verifyComplete();

        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}
