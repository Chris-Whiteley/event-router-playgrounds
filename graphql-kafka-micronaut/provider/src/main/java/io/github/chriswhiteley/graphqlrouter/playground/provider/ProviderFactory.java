package io.github.chriswhiteley.graphqlrouter.playground.provider;

import io.github.chriswhiteley.graphqlrouter.playground.scenarios.DemoBehaviour;
import io.micronaut.context.annotation.*;
import jakarta.inject.Singleton;

@Factory
public class ProviderFactory {
    @Singleton
    DemoBehaviour demonstration(@Value("${demo.region:UK}") String region) {
        return new DemoBehaviour(region);
    }
}
