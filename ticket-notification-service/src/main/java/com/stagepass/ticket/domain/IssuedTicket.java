package com.stagepass.ticket.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "issued_tickets")
public class IssuedTicket {

    public enum Status {
        ACTIVE,
        VOIDED
    }

    @Id
    private String id;
    @Indexed(unique = true)
    private String bookingId;
    @Indexed(unique = true)
    private String ticketCode;
    private String eventId;
    private String eventTitle;
    private String venue;
    private String customerEmail;
    private String tierName;
    private int quantity;
    private String qrPayload;
    private Status status;
    private Instant issuedAt;

    public IssuedTicket() {
    }

    public IssuedTicket(
            String id,
            String bookingId,
            String ticketCode,
            String eventId,
            String eventTitle,
            String venue,
            String customerEmail,
            String tierName,
            int quantity,
            String qrPayload,
            Status status,
            Instant issuedAt
    ) {
        this.id = id;
        this.bookingId = bookingId;
        this.ticketCode = ticketCode;
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.venue = venue;
        this.customerEmail = customerEmail;
        this.tierName = tierName;
        this.quantity = quantity;
        this.qrPayload = qrPayload;
        this.status = status;
        this.issuedAt = issuedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }

    public String getTicketCode() { return ticketCode; }
    public void setTicketCode(String ticketCode) { this.ticketCode = ticketCode; }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }

    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

    public String getTierName() { return tierName; }
    public void setTierName(String tierName) { this.tierName = tierName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getQrPayload() { return qrPayload; }
    public void setQrPayload(String qrPayload) { this.qrPayload = qrPayload; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public Instant getIssuedAt() { return issuedAt; }
    public void setIssuedAt(Instant issuedAt) { this.issuedAt = issuedAt; }
}
