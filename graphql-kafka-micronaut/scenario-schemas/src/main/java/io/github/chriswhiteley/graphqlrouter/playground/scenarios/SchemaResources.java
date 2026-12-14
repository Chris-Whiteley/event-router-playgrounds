package io.github.chriswhiteley.graphqlrouter.playground.scenarios;

import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Loads SDL from the classpath, including when packaged in a JAR. */
public final class SchemaResources {
    private SchemaResources() {}
    public static TypeDefinitionRegistry load(String path) {
        var stream = SchemaResources.class.getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing GraphQL schema: " + path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return new SchemaParser().parse(reader);
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot read GraphQL schema: " + path, failure);
        }
    }
}
