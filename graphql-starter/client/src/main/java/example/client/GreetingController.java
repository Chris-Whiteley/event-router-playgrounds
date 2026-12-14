package example.client;

import io.github.chriswhiteley.eventrouter.*;
import io.github.chriswhiteley.graphqlrouter.client.GraphQlCapabilityRegistry;
import io.github.chriswhiteley.graphqlrouter.contracts.GraphQlEvents;
import io.github.chriswhiteley.graphqlrouter.execution.GraphQlExecutionResults;
import io.micronaut.http.annotation.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Thin demonstration HTTP adapter; results retain one outcome per provider. */
@Controller
public class GreetingController {
    private final GreetingClient greetings;
    private final GraphQlCapabilityRegistry registry;
    private final EventDispatcher dispatcher;
    public GreetingController(GreetingClient greetings, GraphQlCapabilityRegistry registry, EventDispatcher dispatcher) {
        this.greetings = greetings;
        this.registry = registry;
        this.dispatcher = dispatcher;
    }
    @Get("/greet{?name}")
    public CompletableFuture<GraphQlExecutionResults> greet(@QueryValue String name) {
        return greetings.greet(name);
    }
    @Get("/providers")
    public List<Map<String, Object>> providers() {
        return registry.snapshot().stream().map(entry -> {
            boolean ready = dispatcher.generateDispatchNote(new NamedEvent(GraphQlEvents.EXECUTION_REQUESTED,
                    Set.of(entry.service().serviceId()))).getRemoteServices().contains(entry.service().serviceId());
            return Map.<String, Object>of("serviceId", entry.service().serviceId(),
                    "domain", entry.service().domain().value(), "ready", ready);
        }).toList();
    }
}
