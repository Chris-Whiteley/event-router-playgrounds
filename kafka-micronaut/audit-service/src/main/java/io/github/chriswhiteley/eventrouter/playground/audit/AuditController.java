package io.github.chriswhiteley.eventrouter.playground.audit;

import io.github.chriswhiteley.eventrouter.Event;
import io.github.chriswhiteley.eventrouter.EventDispatcher;
import io.github.chriswhiteley.eventrouter.playground.events.AuditRequested;
import io.github.chriswhiteley.eventrouter.playground.events.EventNames;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Controller("/audit")
public class AuditController {

    private final AuditEventHandler eventHandler;
    private final EventDispatcher eventDispatcher;

    public AuditController(AuditEventHandler eventHandler, EventDispatcher eventDispatcher) {
        this.eventHandler = eventHandler;
        this.eventDispatcher = eventDispatcher;
    }

    @Post("/requests")
    public Map<String, Object> requestAudit() {
        String requestId = UUID.randomUUID().toString();
        AuditRequested request = new AuditRequested(requestId, Instant.now());
        var note = eventDispatcher.dispatchEvent(new Event<>(EventNames.AUDIT_REQUESTED, request));

        return Map.of(
                "event", EventNames.AUDIT_REQUESTED,
                "requestId", requestId,
                "localEndpoints", note.getLocalEndPoints(),
                "remoteServices", note.getRemoteServices()
        );
    }

    @Get("/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("handledCount", eventHandler.handledCount());
        status.put("lastOrderId", eventHandler.lastOrderId());
        status.put("lastSourceService", eventHandler.lastSourceService());
        return status;
    }
}
