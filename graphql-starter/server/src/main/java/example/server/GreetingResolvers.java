package example.server;

import graphql.schema.DataFetchingEnvironment;
import jakarta.inject.Singleton;

@Singleton
public class GreetingResolvers {
    private final GreetingService greetings;
    public GreetingResolvers(GreetingService greetings) { this.greetings = greetings; }
    public String greeting(DataFetchingEnvironment environment) {
        return greetings.greet(environment.getArgument("name"));
    }
}
