package io.github.chriswhiteley.graphqlrouter.playground.provider;

import graphql.GraphQL;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.DemoBehaviour;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.commerce.*;
import io.micronaut.context.annotation.*;
import jakarta.inject.Singleton;

/** Application wiring: service, resolvers and a single executable GraphQL engine. */
@Factory
@Requires(property = "demo.scenario", value = "commerce")
public class CommerceGraphQlFactory {
    @Singleton
    CustomerService service(@Value("${demo.region:UK}") String region) {
        return new CustomerService(region);
    }

    @Singleton
    CustomerResolvers resolvers(CustomerService service, DemoBehaviour demonstration) {
        return new CustomerResolvers(service, demonstration);
    }

    @Singleton
    GraphQL graphQL(CustomerResolvers resolvers) {
        return CommerceSchema.create(resolvers);
    }
}
