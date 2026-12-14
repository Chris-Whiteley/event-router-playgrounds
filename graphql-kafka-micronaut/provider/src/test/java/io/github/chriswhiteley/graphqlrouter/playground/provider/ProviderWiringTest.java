package io.github.chriswhiteley.graphqlrouter.playground.provider;

import graphql.GraphQL;
import io.github.chriswhiteley.eventrouter.*;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.commerce.*;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.network.*;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.*;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ProviderWiringTest {
    @Test void commerceWiresOneSchemaWithCustomerResolversAndService() {
        try (var context = context("commerce", "UK")) {
            assertEquals(1, context.getBeansOfType(GraphQL.class).size());
            assertNotNull(context.getBean(CustomerService.class));
            assertNotNull(context.getBean(CustomerResolvers.class));
            assertFalse(context.containsBean(DeviceResolvers.class));
            var result = context.getBean(GraphQL.class).execute("{customerSearch(term:\"Chris\"){name country}}");
            assertTrue(result.getErrors().isEmpty());
            var customers = (List<Map<String, Object>>)((Map<?, ?>)result.getData()).get("customerSearch");
            assertEquals("Chris", customers.getFirst().get("name"));
            assertEquals("UK", customers.getFirst().get("country"));
        }
    }
    @Test void networkWiresOneSchemaWithDeviceResolversAndService() {
        try (var context = context("network", "TX")) {
            assertEquals(1, context.getBeansOfType(GraphQL.class).size());
            assertNotNull(context.getBean(DeviceService.class));
            assertNotNull(context.getBean(DeviceResolvers.class));
            assertFalse(context.containsBean(CustomerResolvers.class));
            var result = context.getBean(GraphQL.class).execute("{devices(status:OFFLINE){hostname}}");
            assertTrue(result.getErrors().isEmpty());
            var devices = (List<Map<String, Object>>)((Map<?, ?>)result.getData()).get("devices");
            assertEquals("tx-switch-01", devices.getFirst().get("hostname"));
        }
    }
    private ApplicationContext context(String scenario, String region) {
        return ApplicationContext.run(Map.of("demo.scenario", scenario, "demo.region", region,
                "graphql-domain-router.enabled", false), "provider-wiring-test");
    }
    // Test application assembly without starting the Kafka transport.
    @Factory @Requires(env = "provider-wiring-test")
    static class TestStartup {
        @Singleton @Replaces(Startup.class)
        Startup startup() {
            var handlers = new EventHandlers(endpoint -> { throw new AssertionError(); });
            return new Startup(handlers, List::of, new EventDispatcher(handlers)) {
                @Override public void start() {}
            };
        }
    }
}
