package io.github.chriswhiteley.graphqlrouter.playground.scenarios;
import org.junit.jupiter.api.Test;
import graphql.GraphQL;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.commerce.*;
import io.github.chriswhiteley.graphqlrouter.playground.scenarios.network.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class DemoSchemasTest {
    private GraphQL commerce(String region) {
        return CommerceSchema.create(new CustomerResolvers(new CustomerService(region), new DemoBehaviour(region)));
    }
    @Test void missingSchemaFailsClearly() {
        assertThrows(IllegalStateException.class, () -> SchemaResources.load("/graphql/missing.graphqls"));
    }
    @Test void commerceUsesIndependentRegionalDataAndArgumentsAreValidated() {
        for (var region : List.of("UK", "US")) {
            var graphQL = commerce(region);
            var result = graphQL.execute("{customerSearch(term:\"\"){id country}}");
            assertTrue(result.getErrors().isEmpty());
            var customers = (List<Map<String, Object>>) ((Map<?, ?>)result.getData()).get("customerSearch");
            assertEquals(2, customers.size()); assertEquals(region, customers.getFirst().get("country"));
            assertFalse(graphQL.execute("{customerSearch}").getErrors().isEmpty());
        }
    }
    @Test void networkUsesDifferentDomainVocabularyAndFiltersOfflineDevices() {
        var result = NetworkSchema.create(new DeviceResolvers(new DeviceService("TX"), new DemoBehaviour("TX"))).execute("{devices(status:OFFLINE){hostname status}}");
        assertTrue(result.getErrors().isEmpty());
        var devices = (List<Map<String, Object>>)((Map<?, ?>)result.getData()).get("devices");
        assertEquals(1, devices.size()); assertEquals("tx-switch-01", devices.getFirst().get("hostname"));
    }
    @Test void resolverFailureCanBeRestrictedToOneRegion() {
        assertTrue(commerce("UK").execute("{customerSearch(term:\"\",failIn:\"US\"){id}}").getErrors().isEmpty());
        assertFalse(commerce("US").execute("{customerSearch(term:\"\",failIn:\"US\"){id}}").getErrors().isEmpty());
    }
}
