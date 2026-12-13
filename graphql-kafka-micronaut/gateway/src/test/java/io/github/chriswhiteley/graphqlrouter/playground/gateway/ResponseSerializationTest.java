package io.github.chriswhiteley.graphqlrouter.playground.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.*;
import jakarta.inject.Singleton;
import io.github.chriswhiteley.eventrouter.*;
import io.github.chriswhiteley.graphqlrouter.execution.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ResponseSerializationTest {
    @Test void gatewayPreservesExplicitNullsWithoutAddingAbsentGraphQlData() throws Exception {
        try (var context = ApplicationContext.builder().environments("response-json-test")
                .properties(Map.of("graphql-domain-router.enabled", false)).start()) {
            var mapper = context.getBean(ObjectMapper.class);
            Map<String, Object> executionError = new LinkedHashMap<>();
            executionError.put("data", null);
            executionError.put("errors", List.of(Map.of("message", "Resolver failed")));
            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("optional", null);
            fields.put("items", Arrays.asList("value", null));
            var aggregate = new GraphQlExecutionResults("test", List.of(
                    result(executionError), result(Map.of("data", fields)),
                    result(Map.of("errors", List.of(Map.of("message", "Invalid argument"))))), null);
            var json = mapper.readTree(mapper.writeValueAsBytes(aggregate)).get("results");
            assertTrue(json.get(0).get("response").has("data"), "Execution errors must retain explicit data:null");
            assertTrue(json.get(0).get("response").get("data").isNull());
            assertTrue(json.get(1).get("response").get("data").has("optional"));
            assertTrue(json.get(1).get("response").get("data").get("optional").isNull());
            assertTrue(json.get(1).get("response").get("data").get("items").get(1).isNull());
            assertFalse(json.get(2).get("response").has("data"), "Validation errors must keep data absent");
        }
    }
    // Exercise the real application Jackson configuration without starting Kafka.
    @Factory @Requires(env = "response-json-test")
    static class TestStartup {
        @Singleton @Replaces(Startup.class)
        Startup disabledRouterStartup() {
            var handlers = new EventHandlers(endpoint -> { throw new AssertionError(); });
            return new Startup(handlers, List::of, new EventDispatcher(handlers)) {
                @Override public void start() {}
            };
        }
    }
    private ProviderExecutionResult result(Map<String, Object> response) {
        return new ProviderExecutionResult("provider", "commerce.us", ExecutionStatus.COMPLETED, response, null, null);
    }
}
