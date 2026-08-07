package io.github.chriswhiteley.eventrouter.playground.notifications;

import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller("/notifications")
public class NotificationsController {

    private final NotificationEventHandler eventHandler;

    public NotificationsController(NotificationEventHandler eventHandler) {
        this.eventHandler = eventHandler;
    }

    @Get("/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("handledCount", eventHandler.handledCount());
        status.put("lastOrderId", eventHandler.lastOrderId());
        status.put("lastSourceService", eventHandler.lastSourceService());
        status.put("auditRequestHandledCount", eventHandler.auditRequestHandledCount());
        status.put("lastAuditRequestId", eventHandler.lastAuditRequestId());
        status.put("lastAuditRequestSourceService", eventHandler.lastAuditRequestSourceService());
        return status;
    }
}
