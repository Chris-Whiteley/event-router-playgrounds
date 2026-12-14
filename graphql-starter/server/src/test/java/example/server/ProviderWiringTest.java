package example.server;

import graphql.GraphQL;
import io.github.chriswhiteley.eventrouter.*;
import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.*;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ProviderWiringTest {
    @Test void applicationInjectsServiceAndResolversIntoOneSchema() {
        try (var context = ApplicationContext.run(Map.of("graphql-domain-router.enabled", false,
                "starter.region", "US"), "starter-wiring-test")) {
            assertEquals(1, context.getBeansOfType(GraphQL.class).size());
            assertNotNull(context.getBean(GreetingService.class));
            assertNotNull(context.getBean(GreetingResolvers.class));
            var result = context.getBean(GraphQL.class).execute("{greeting(name:\"Chris\")}");
            assertTrue(result.getErrors().isEmpty());
            assertEquals("Hello Chris from US", ((Map<?, ?>)result.getData()).get("greeting"));
            assertThrows(ClassNotFoundException.class,
                    () -> Class.forName("io.micronaut.http.server.netty.NettyHttpServer"));
        }
    }
    @Factory @Requires(env = "starter-wiring-test")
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
