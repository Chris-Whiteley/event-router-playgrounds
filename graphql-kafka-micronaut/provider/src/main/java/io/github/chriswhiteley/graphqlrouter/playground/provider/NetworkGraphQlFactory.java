package io.github.chriswhiteley.graphqlrouter.playground.provider;

import graphql.GraphQL;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.DemoBehaviour;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.network.*;
import io.micronaut.context.annotation.*;
import jakarta.inject.Singleton;

/** Application wiring: service, resolvers and a single executable GraphQL engine. */
@Factory
@Requires(property = "demo.scenario", value = "network")
public class NetworkGraphQlFactory {
    @Singleton
    DeviceService service(@Value("${demo.region:UK}") String region) {
        return new DeviceService(region);
    }

    @Singleton
    DeviceResolvers resolvers(DeviceService service, DemoBehaviour demonstration) {
        return new DeviceResolvers(service, demonstration);
    }

    @Singleton
    GraphQL graphQL(DeviceResolvers resolvers) {
        return NetworkSchema.create(resolvers);
    }
}
