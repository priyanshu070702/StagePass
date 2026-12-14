package com.stagepass.booking.repository;

import com.stagepass.booking.domain.Booking;
import com.stagepass.booking.domain.BookingStatus;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

import java.time.Instant;

public interface BookingRepository extends ReactiveMongoRepository<Booking, String> {

    Flux<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, Instant cutoff);

    Flux<Booking> findByCustomerEmailOrderByCreatedAtDesc(String customerEmail);
}
