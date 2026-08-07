package io.github.chriswhiteley.eventrouter.playground.notifications;

import io.github.chriswhiteley.eventrouter.Access;
import io.github.chriswhiteley.eventrouter.EventHandler;
import io.github.chriswhiteley.eventrouter.GlobalEvent;
import io.github.chriswhiteley.eventrouter.playground.events.AuditRequested;
import io.github.chriswhiteley.eventrouter.playground.events.EventNames;
import io.github.chriswhiteley.eventrouter.playground.events.OrderPlaced;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Singleton
public class NotificationEventHandler {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationEventHandler.class);

    private final AtomicInteger handledCount = new AtomicInteger();
    private final AtomicReference<String> lastOrderId = new AtomicReference<>();
    private final AtomicReference<String> lastSourceService = new AtomicReference<>();
    private final AtomicInteger auditRequestHandledCount = new AtomicInteger();
    private final AtomicReference<String> lastAuditRequestId = new AtomicReference<>();
    private final AtomicReference<String> lastAuditRequestSourceService = new AtomicReference<>();

    @EventHandler(name = EventNames.ORDER_PLACED, access = Access.GLOBAL)
    public void onOrderPlaced(GlobalEvent<OrderPlaced> event) {
        OrderPlaced order = event.getSource();
        lastOrderId.set(order.orderId());
        lastSourceService.set(event.getFromServiceId());
        int count = handledCount.incrementAndGet();
        LOG.info("Received global {} event for order {} from {} (count={})",
                EventNames.ORDER_PLACED, order.orderId(), event.getFromServiceId(), count);
    }

    @EventHandler(name = EventNames.AUDIT_REQUESTED, access = Access.GLOBAL)
    public void onAuditRequested(GlobalEvent<AuditRequested> event) {
        AuditRequested request = event.getSource();
        lastAuditRequestId.set(request.requestId());
        lastAuditRequestSourceService.set(event.getFromServiceId());
        int count = auditRequestHandledCount.incrementAndGet();
        LOG.info("Received global {} event for request {} from {} (count={})",
                EventNames.AUDIT_REQUESTED, request.requestId(), event.getFromServiceId(), count);
    }

    public int handledCount() {
        return handledCount.get();
    }

    public String lastOrderId() {
        return lastOrderId.get();
    }

    public String lastSourceService() {
        return lastSourceService.get();
    }

    public int auditRequestHandledCount() {
        return auditRequestHandledCount.get();
    }

    public String lastAuditRequestId() {
        return lastAuditRequestId.get();
    }

    public String lastAuditRequestSourceService() {
        return lastAuditRequestSourceService.get();
    }
}
