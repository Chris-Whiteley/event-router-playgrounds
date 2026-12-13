package io.github.chriswhiteley.graphqlrouter.playground.scenarios;

import graphql.GraphQL;
import graphql.schema.idl.*;
import java.util.*;

/** Same contracts, different local data at each provider. No database or HTTP endpoint is needed. */
public final class DemoSchemas {
    private DemoSchemas() {}
    public static GraphQL create(String scenario, String region) {
        String sdl;
        RuntimeWiring wiring;
        if (scenario.equals("commerce")) {
            sdl = """
                type Customer { id: ID! name: String! country: String! }
                type Query {
                  customerSearch(term: String!, limit: Int = 10, failIn: String,
                                 delayIn: String, delayMillis: Int = 0): [Customer!]!
                }
                """;
            wiring = RuntimeWiring.newRuntimeWiring().type("Query", type -> type.dataFetcher("customerSearch", env -> {
                simulate(region, env.getArgument("failIn"), env.getArgument("delayIn"), env.getArgument("delayMillis"));
                int limit = env.getArgument("limit");
                if (limit < 0 || limit > 100) throw new IllegalArgumentException("limit must be between 0 and 100");
                String term = env.getArgument("term");
                return List.of(Map.of("id", region+"-100", "name", region.equals("UK") ? "Alice" : "Alex", "country", region),
                        Map.of("id", region+"-200", "name", region.equals("UK") ? "Chris" : "Sam", "country", region))
                        .stream().filter(customer -> customer.get("name").toLowerCase(Locale.ROOT)
                                .contains(term.toLowerCase(Locale.ROOT))).limit(limit).toList();
            })).build();
        } else if (scenario.equals("network")) {
            sdl = """
                enum DeviceStatus { ONLINE OFFLINE }
                type Device { id: ID! hostname: String! address: String! status: DeviceStatus! lastSeen: String! }
                type Query {
                  devices(status: DeviceStatus, failIn: String, delayIn: String, delayMillis: Int = 0): [Device!]!
                }
                """;
            wiring = RuntimeWiring.newRuntimeWiring().type("Query", type -> type.dataFetcher("devices", env -> {
                simulate(region, env.getArgument("failIn"), env.getArgument("delayIn"), env.getArgument("delayMillis"));
                String status = env.getArgument("status");
                return List.of(Map.of("id", region+"-router", "hostname", region.toLowerCase(Locale.ROOT)+"-router-01",
                                "address", "192.0.2.10", "status", "ONLINE", "lastSeen", "2026-12-13T12:00:00Z"),
                        Map.of("id", region+"-switch", "hostname", region.toLowerCase(Locale.ROOT)+"-switch-01",
                                "address", "192.0.2.20", "status", "OFFLINE", "lastSeen", "2026-12-13T11:45:00Z"))
                        .stream().filter(device -> status == null || status.equals(device.get("status"))).toList();
            })).build();
        } else throw new IllegalArgumentException("Unknown demo scenario: " + scenario);
        return GraphQL.newGraphQL(new SchemaGenerator().makeExecutableSchema(new SchemaParser().parse(sdl), wiring)).build();
    }
    private static void simulate(String region, String failIn, String delayIn, Integer delayMillis) throws InterruptedException {
        if (delayMillis == null) delayMillis = 0;
        if (delayMillis < 0 || delayMillis > 10_000) throw new IllegalArgumentException("delayMillis must be between 0 and 10000");
        if (region.equals(failIn)) throw new IllegalStateException("Demonstration resolver failure in " + region);
        if (delayMillis > 0 && (delayIn == null || region.equals(delayIn))) Thread.sleep(delayMillis);
    }
}
