package example.client;

import io.github.chriswhiteley.graphqlrouter.client.GraphQlClient;
import io.github.chriswhiteley.graphqlrouter.execution.*;
import jakarta.inject.Singleton;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Can also be called directly from backend code without an HTTP controller. */
@Singleton
public class GreetingClient {
    private final GraphQlClient client;
    public GreetingClient(GraphQlClient client) { this.client = client; }
    public CompletableFuture<GraphQlExecutionResults> greet(String name) {
        var request = new GraphQlRequest(
                "query Greet($name: String!) { greeting(name: $name) }",
                Map.of("name", name), "Greet");
        return client.execute(request, ExecutionOptions.defaults());
    }
}
