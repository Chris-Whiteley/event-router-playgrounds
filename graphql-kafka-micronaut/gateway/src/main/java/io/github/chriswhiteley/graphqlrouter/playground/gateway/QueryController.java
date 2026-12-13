package io.github.chriswhiteley.graphqlrouter.playground.gateway;

import io.github.chriswhiteley.eventrouter.*;
import io.github.chriswhiteley.graphqlrouter.client.*;
import io.github.chriswhiteley.graphqlrouter.contracts.GraphQlEvents;
import io.github.chriswhiteley.graphqlrouter.execution.*;
import io.micronaut.core.annotation.Introspected;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** A demonstration aggregation API, not a standard GraphQL-over-HTTP /graphql endpoint. */
@Controller
public class QueryController {
    private final GraphQlClient client;
    private final GraphQlCapabilityRegistry registry;
    private final EventDispatcher dispatcher;
    public QueryController(GraphQlClient client, GraphQlCapabilityRegistry registry, EventDispatcher dispatcher) {
        this.client = client; this.registry = registry; this.dispatcher = dispatcher;
    }
    @Get("/providers")
    public List<Map<String, Object>> providers() {
        return registry.snapshot().stream().map(entry -> {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("serviceId", entry.service().serviceId()); details.put("domain", entry.service().domain().value());
            details.put("queries", entry.capabilities().queries()); details.put("schemaVersion", entry.capabilities().schemaVersion());
            details.put("ready", dispatcher.generateDispatchNote(new NamedEvent(GraphQlEvents.EXECUTION_REQUESTED,
                    Set.of(entry.service().serviceId()))).getRemoteServices().contains(entry.service().serviceId()));
            return details;
        }).toList();
    }
    @Post("/queries")
    public CompletableFuture<HttpResponse<?>> execute(@Body QueryInput input) {
        try {
            var request = new GraphQlRequest(input.query(), input.variables(), input.operationName());
            var options = new ExecutionOptions(Optional.ofNullable(input.domain()).map(Domain::new),
                    Duration.ofMillis(input.timeoutMillis() == null ? 3000 : input.timeoutMillis()), "v1");
            return client.execute(request, options).<HttpResponse<?>>handle((result, failure) -> failure == null
                    ? HttpResponse.ok(result) : HttpResponse.badRequest(Map.of("error", message(failure))));
        } catch (RuntimeException invalid) {
            return CompletableFuture.completedFuture(HttpResponse.badRequest(Map.of("error", message(invalid))));
        }
    }
    private String message(Throwable failure) {
        while (failure.getCause() != null) failure = failure.getCause();
        return failure.getMessage() == null ? "Invalid request" : failure.getMessage();
    }
    @Introspected
    public record QueryInput(String query, Map<String, Object> variables, String operationName, String domain, Long timeoutMillis) {}
}
