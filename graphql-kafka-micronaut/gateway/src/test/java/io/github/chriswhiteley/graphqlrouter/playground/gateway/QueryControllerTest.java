package io.github.chriswhiteley.graphqlrouter.playground.gateway;
import io.github.chriswhiteley.eventrouter.*;
import io.github.chriswhiteley.graphqlrouter.client.*;
import io.github.chriswhiteley.graphqlrouter.execution.GraphQlExecutionResults;
import io.github.chriswhiteley.graphqlrouter.schema.GraphQlSchemaInspector;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class QueryControllerTest {
    @Test void emptyDiscoveryIsAnExplicitAggregationResult() {
        var dispatcher = new EventDispatcher(new EventHandlers(endpoint -> { throw new AssertionError(); }));
        var registry = new GraphQlCapabilityRegistry(new Domain("commerce"), Clock.systemUTC(), new GraphQlSchemaInspector(), ignored -> true);
        try (var client = new GraphQlClient(registry, new Domain("commerce"), dispatcher, Clock.systemUTC())) {
            var controller = new QueryController(client, registry, dispatcher);
            var response = controller.execute(new QueryController.QueryInput("{customerSearch(term:\"\"){id}}", Map.of(), null, null, 100L)).join();
            assertEquals(200, response.getStatus().getCode());
            assertEquals("NO_PROVIDER", ((GraphQlExecutionResults)response.body()).failureCode());
            assertTrue(controller.providers().isEmpty());
        }
    }
    @Test void malformedQueriesAndInvalidScopesAreBadRequests() {
        var dispatcher = new EventDispatcher(new EventHandlers(endpoint -> { throw new AssertionError(); }));
        var registry = new GraphQlCapabilityRegistry(new Domain("commerce"), Clock.systemUTC(), new GraphQlSchemaInspector(), ignored -> true);
        try (var client = new GraphQlClient(registry, new Domain("commerce"), dispatcher, Clock.systemUTC())) {
            var controller = new QueryController(client, registry, dispatcher);
            assertEquals(400, controller.execute(new QueryController.QueryInput("{", Map.of(), null, null, 100L)).join().getStatus().getCode());
            assertEquals(400, controller.execute(new QueryController.QueryInput("{ping}", Map.of(), null, "network", 100L)).join().getStatus().getCode());
            assertEquals(400, controller.execute(new QueryController.QueryInput("{ping}", Map.of(), null, null, 0L)).join().getStatus().getCode());
        }
    }
}
