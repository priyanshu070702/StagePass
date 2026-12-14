package com.stagepass.catalog.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "events")
public class Event {

    @Id
    private String id;
    private String title;
    private String venue;
    private Instant eventDate;
    private List<TicketTier> tiers;
    @Version
    private Long version;
    private Instant createdAt;

    public Event() {
    }

    public Event(String id, String title, String venue, Instant eventDate, List<TicketTier> tiers, Instant createdAt) {
        this.id = id;
        this.title = title;
        this.venue = venue;
        this.eventDate = eventDate;
        this.tiers = tiers;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }

    public Instant getEventDate() { return eventDate; }
    public void setEventDate(Instant eventDate) { this.eventDate = eventDate; }

    public List<TicketTier> getTiers() { return tiers; }
    public void setTiers(List<TicketTier> tiers) { this.tiers = tiers; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
