package io.github.chriswhiteley.graphqlrouter.playground.scenarios.commerce;

import graphql.schema.DataFetchingEnvironment;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.DemoBehaviour;
import java.util.*;

/** Adapts GraphQL arguments to application service calls. */
public final class CustomerResolvers {
    private final CustomerService customers;
    private final DemoBehaviour demonstration;
    public CustomerResolvers(CustomerService customers, DemoBehaviour demonstration) {
        this.customers = customers;
        this.demonstration = demonstration;
    }
    public List<Map<String, String>> search(DataFetchingEnvironment environment) throws InterruptedException {
        demonstration.simulate(environment.getArgument("failIn"), environment.getArgument("delayIn"), environment.getArgument("delayMillis"));
        return customers.search(environment.getArgument("term"), environment.getArgument("limit"));
    }
}
