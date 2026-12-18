package example.server;

import graphql.ExecutionInput;
import graphql.ExceptionWhileDataFetching;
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
        for (var blankName : new String[]{"", "   "}) {
            var execution = engine().execute(ExecutionInput.newExecutionInput()
                    .query("query($name:String!){greeting(name:$name)}")
                    .variables(Map.of("name", blankName)).build());
            assertFalse(execution.getErrors().isEmpty());
            assertTrue(execution.isDataPresent());
            var error = execution.getErrors().getFirst();
            assertInstanceOf(ExceptionWhileDataFetching.class, error);
            assertInstanceOf(IllegalArgumentException.class, ((ExceptionWhileDataFetching) error).getException());
            assertEquals("Name must not be blank", ((ExceptionWhileDataFetching) error).getException().getMessage());
            assertNull(execution.getData());
        }
    }
}
