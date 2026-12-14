package com.stagepass.booking.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class HoldExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(HoldExpirationScheduler.class);

    private final BookingService bookingService;

    public HoldExpirationScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "30000")
    public void sweepExpiredHolds() {
        bookingService.expireStaleBookings()
                .doOnError(err -> log.error("Error expiring stale booking holds", err))
                .subscribe();
    }
}
