package io.github.chriswhiteley.graphqlrouter.playground.scenarios.commerce;

import java.util.*;

/** Sample business service. It has no GraphQL or messaging dependencies. */
public final class CustomerService {
    private final String region;
    public CustomerService(String region) { this.region = region; }
    public List<Map<String, String>> search(String term, int limit) {
        if (limit < 0 || limit > 100) throw new IllegalArgumentException("limit must be between 0 and 100");
        return List.of(Map.of("id", region + "-100", "name", region.equals("UK") ? "Alice" : "Alex", "country", region),
                Map.of("id", region + "-200", "name", region.equals("UK") ? "Chris" : "Sam", "country", region))
                .stream().filter(customer -> customer.get("name").toLowerCase(Locale.ROOT)
                        .contains(term.toLowerCase(Locale.ROOT))).limit(limit).toList();
    }
}
