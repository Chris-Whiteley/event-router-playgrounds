package io.github.chriswhiteley.graphqlrouter.playground.scenarios;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class DemoSchemasTest {
    @Test void commerceUsesIndependentRegionalDataAndArgumentsAreValidated() {
        for (var region : List.of("UK", "US")) {
            var graphQL = DemoSchemas.create("commerce", region);
            var result = graphQL.execute("{customerSearch(term:\"\"){id country}}");
            assertTrue(result.getErrors().isEmpty());
            var customers = (List<Map<String, Object>>) ((Map<?, ?>)result.getData()).get("customerSearch");
            assertEquals(2, customers.size()); assertEquals(region, customers.getFirst().get("country"));
            assertFalse(graphQL.execute("{customerSearch}").getErrors().isEmpty());
        }
    }
    @Test void networkUsesDifferentDomainVocabularyAndFiltersOfflineDevices() {
        var result = DemoSchemas.create("network", "TX").execute("{devices(status:OFFLINE){hostname status}}");
        assertTrue(result.getErrors().isEmpty());
        var devices = (List<Map<String, Object>>)((Map<?, ?>)result.getData()).get("devices");
        assertEquals(1, devices.size()); assertEquals("tx-switch-01", devices.getFirst().get("hostname"));
    }
    @Test void resolverFailureCanBeRestrictedToOneRegion() {
        assertTrue(DemoSchemas.create("commerce", "UK").execute("{customerSearch(term:\"\",failIn:\"US\"){id}}").getErrors().isEmpty());
        assertFalse(DemoSchemas.create("commerce", "US").execute("{customerSearch(term:\"\",failIn:\"US\"){id}}").getErrors().isEmpty());
    }
}
