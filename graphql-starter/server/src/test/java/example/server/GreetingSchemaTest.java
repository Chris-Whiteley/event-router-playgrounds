package example.server;

import graphql.ExecutionInput;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class GreetingSchemaTest {
    private graphql.GraphQL engine() {
        return new GraphQlFactory().graphQL(new GreetingResolvers(new GreetingService("UK")));
    }
    @Test void resourceSchemaUsesVariablesAndSeparateService() {
        var result = engine().execute(ExecutionInput.newExecutionInput()
                .query("query Greet($name:String!){greeting(name:$name)}")
                .variables(Map.of("name", "Chris")).build());
        assertTrue(result.getErrors().isEmpty());
        assertEquals("Hello Chris from UK", ((Map<?, ?>)result.getData()).get("greeting"));
    }
    @Test void validationAndResolverErrorsRemainDifferent() {
        var validation = engine().execute("{greeting}");
        assertFalse(validation.getErrors().isEmpty());
        assertFalse(validation.isDataPresent());
        var execution = engine().execute(ExecutionInput.newExecutionInput()
                .query("query($name:String!){greeting(name:$name)}").variables(Map.of("name", "")).build());
        assertFalse(execution.getErrors().isEmpty());
        assertTrue(execution.isDataPresent());
        assertNull(execution.getData());
    }
}
