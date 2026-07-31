package io.github.chriswhiteley.eventrouter.playground.events;

import java.time.Instant;

public record OrderPlaced(String orderId, Instant placedAt) {
}
