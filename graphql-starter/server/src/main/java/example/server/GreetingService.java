package example.server;

import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;

/** Business logic: no GraphQL or transport dependency. */
@Singleton
public class GreetingService {
    private final String region;
    public GreetingService(@Value("${starter.region:UK}") String region) {
        this.region = region;
    }
    public String greet(String name) {
        if (name.isBlank()) throw new IllegalArgumentException("Name must not be blank");
        return "Hello " + name + " from " + region;
    }
}
