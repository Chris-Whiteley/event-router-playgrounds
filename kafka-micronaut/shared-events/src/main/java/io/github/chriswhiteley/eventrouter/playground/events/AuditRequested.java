package io.github.chriswhiteley.eventrouter.playground.events;

import java.time.Instant;

public record AuditRequested(String requestId, Instant requestedAt) {
}
