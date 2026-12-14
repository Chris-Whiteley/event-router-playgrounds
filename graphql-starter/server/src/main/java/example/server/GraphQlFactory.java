package example.server;

import graphql.GraphQL;
import graphql.schema.idl.*;
import io.micronaut.context.annotation.Factory;
import jakarta.inject.Singleton;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** One executable schema; the integration advertises and serves it automatically. */
@Factory
public class GraphQlFactory {
    @Singleton
    GraphQL graphQL(GreetingResolvers resolvers) {
        var stream = getClass().getResourceAsStream("/graphql/greeting.graphqls");
        if (stream == null) throw new IllegalStateException("Missing greeting.graphqls");
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var schema = new SchemaParser().parse(reader);
            var wiring = RuntimeWiring.newRuntimeWiring()
                    .type("Query", type -> type.dataFetcher("greeting", resolvers::greeting))
                    .build();
            return GraphQL.newGraphQL(new SchemaGenerator().makeExecutableSchema(schema, wiring)).build();
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
