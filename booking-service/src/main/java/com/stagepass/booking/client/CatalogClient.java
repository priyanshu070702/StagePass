package com.stagepass.booking.client;

import com.stagepass.booking.service.BookingConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@Component
public class CatalogClient {

    private final WebClient webClient;

    public CatalogClient(
            WebClient.Builder builder,
            @Value("${stagepass.catalog.base-url}") String catalogBaseUrl
    ) {
        this.webClient = builder.baseUrl(catalogBaseUrl).build();
    }

    public Mono<ReservationResult> reserveSeats(String eventId, String tierName, int quantity) {
        return webClient.post()
                .uri("/api/events/{eventId}/reserve", eventId)
                .bodyValue(new ReserveRequest(tierName, quantity))
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response ->
                        response.bodyToMono(ProblemDetail.class)
                                .defaultIfEmpty(ProblemDetail.forStatus(response.statusCode()))
                                .flatMap(detail -> Mono.error(new BookingConflictException(
                                        detail.getDetail() != null ? detail.getDetail() : "Seat reservation failed"
                                )))
                )
                .bodyToMono(ReservationResult.class);
    }

    public record ReserveRequest(String tierName, int quantity) {}

    public record ReservationResult(
            String eventId,
            String eventTitle,
            String venue,
            String tierName,
            int quantity,
            BigDecimal unitPrice
    ) {}
}
