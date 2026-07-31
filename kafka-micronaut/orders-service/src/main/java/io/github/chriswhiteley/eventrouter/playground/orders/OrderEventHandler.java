package io.github.chriswhiteley.eventrouter.playground.orders;

import io.github.chriswhiteley.eventrouter.Event;
import io.github.chriswhiteley.eventrouter.EventHandler;
import io.github.chriswhiteley.eventrouter.playground.events.EventNames;
import io.github.chriswhiteley.eventrouter.playground.events.OrderPlaced;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Singleton
public class OrderEventHandler {

    private static final Logger LOG = LoggerFactory.getLogger(OrderEventHandler.class);

    private final AtomicInteger handledCount = new AtomicInteger();
    private final AtomicReference<String> lastOrderId = new AtomicReference<>();

    @EventHandler(name = EventNames.ORDER_PLACED)
    public void onOrderPlaced(Event<OrderPlaced> event) {
        OrderPlaced order = event.getSource();
        lastOrderId.set(order.orderId());
        int count = handledCount.incrementAndGet();
        LOG.info("Handled local {} event for order {} (count={})",
                EventNames.ORDER_PLACED, order.orderId(), count);
    }

    public int handledCount() {
        return handledCount.get();
    }

    public String lastOrderId() {
        return lastOrderId.get();
    }
}
