package io.github.chriswhiteley.graphqlrouter.playground.provider;
import graphql.GraphQL;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.DemoSchemas;
import io.micronaut.context.annotation.Factory;
import io.micronaut.context.annotation.Value;
import jakarta.inject.Singleton;
@Factory
public class ProviderFactory {
    @Singleton GraphQL graphQL(@Value("${demo.scenario:commerce}") String scenario,
                               @Value("${demo.region:UK}") String region) {
        return DemoSchemas.create(scenario, region);
    }
}
