package io.github.chriswhiteley.graphqlrouter.playground.scenarios.commerce;

import graphql.GraphQL;
import graphql.schema.idl.*;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.SchemaResources;

/** Assembles one executable schema from SDL and separately implemented resolvers. */
public final class CommerceSchema {
    private CommerceSchema() {}
    public static GraphQL create(CustomerResolvers resolvers) {
        var schema = SchemaResources.load("/graphql/commerce.graphqls");
        var wiring = RuntimeWiring.newRuntimeWiring()
                .type("Query", type -> type.dataFetcher("customerSearch", resolvers::search))
                .build();
        return GraphQL.newGraphQL(new SchemaGenerator().makeExecutableSchema(schema, wiring)).build();
    }
}
