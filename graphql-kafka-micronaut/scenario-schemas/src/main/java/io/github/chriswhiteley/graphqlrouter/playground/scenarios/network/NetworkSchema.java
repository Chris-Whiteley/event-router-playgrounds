package io.github.chriswhiteley.graphqlrouter.playground.scenarios.network;

import graphql.GraphQL;
import graphql.schema.idl.*;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.SchemaResources;

/** Assembles one executable schema from SDL and separately implemented resolvers. */
public final class NetworkSchema {
    private NetworkSchema() {}
    public static GraphQL create(DeviceResolvers resolvers) {
        var schema = SchemaResources.load("/graphql/network.graphqls");
        var wiring = RuntimeWiring.newRuntimeWiring()
                .type("Query", type -> type.dataFetcher("devices", resolvers::devices))
                .build();
        return GraphQL.newGraphQL(new SchemaGenerator().makeExecutableSchema(schema, wiring)).build();
    }
}
