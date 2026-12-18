---
name: graphql-java-test-review
description: Review or extend GraphQL Java JUnit tests without changing production code or schema behavior. Use for resolver tests, validation-versus-resolver error cases, GraphQL execution assertions, and schema-supported edge cases.
---

# GraphQL Java Test Review

## Workflow

1. Read the schema, resolver, service, and existing JUnit tests before proposing or making changes.
2. Preserve existing validation and missing-argument coverage unless the request explicitly replaces it.
3. For blank or whitespace edge cases, test every value the exercise identifies. Do not infer extra behavior.
4. Make only test changes unless production code or schema changes are explicitly requested.
5. Run the smallest targeted test class or Maven selector that covers the change.

## Assertions

- Distinguish GraphQL validation errors from data-fetching/resolver errors.
- For resolver exceptions, inspect `graphql.ExceptionWhileDataFetching` and its underlying exception rather than asserting the GraphQL wrapper message as the root exception message.
- Assert the exact exception type and exact underlying exception message when both are part of the expected behavior.
- Where a GraphQL field resolves with `null` after a resolver error, assert `ExecutionResult.isDataPresent()` and `getData()` semantics separately.

## Exercise Example

For `GreetingSchemaTest`, preserve the missing-argument test and existing resolver-error coverage, then iterate over both `""` and `"   "`:

```java
for (var blankName : new String[]{"", "   "}) {
    var execution = engine().execute(ExecutionInput.newExecutionInput()
            .query("query($name:String!){greeting(name:$name)}")
            .variables(Map.of("name", blankName)).build());

    assertFalse(execution.getErrors().isEmpty());
    assertTrue(execution.isDataPresent());

    var error = execution.getErrors().getFirst();
    assertInstanceOf(ExceptionWhileDataFetching.class, error);
    assertInstanceOf(IllegalArgumentException.class,
            ((ExceptionWhileDataFetching) error).getException());
    assertEquals("Name must not be blank",
            ((ExceptionWhileDataFetching) error).getException().getMessage());

    assertNull(execution.getData());
}
```

The missing argument remains covered separately through `{greeting}`; it should remain a validation error with no data present. The blank-name inputs are schema-valid `String!` values and must reach the resolver, producing `IllegalArgumentException: Name must not be blank` for both the empty string and whitespace-only string.
