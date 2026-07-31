package io.github.chriswhiteley.eventrouter.playground.orders;

import io.github.chriswhiteley.eventrouter.Event;
import io.github.chriswhiteley.eventrouter.EventDispatcher;
import io.github.chriswhiteley.eventrouter.playground.events.EventNames;
import io.github.chriswhiteley.eventrouter.playground.events.OrderPlaced;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Controller("/orders")
public class OrdersController {

    private final EventDispatcher eventDispatcher;
    private final OrderEventHandler orderEventHandler;

    public OrdersController(
            EventDispatcher eventDispatcher,
            OrderEventHandler orderEventHandler
    ) {
        this.eventDispatcher = eventDispatcher;
        this.orderEventHandler = orderEventHandler;
    }

    @Post("/demo")
    public Map<String, Object> dispatchDemoOrder() {
        String orderId = UUID.randomUUID().toString();
        OrderPlaced order = new OrderPlaced(orderId, Instant.now());
        var note = eventDispatcher.dispatchEvent(new Event<>(EventNames.ORDER_PLACED, order));

        return Map.of(
                "event", EventNames.ORDER_PLACED,
                "orderId", orderId,
                "localEndpoints", note.getLocalEndPoints(),
                "remoteServices", note.getRemoteServices()
        );
    }

    @Get("/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("handledCount", orderEventHandler.handledCount());
        status.put("lastOrderId", orderEventHandler.lastOrderId());
        return status;
    }
}
