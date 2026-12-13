package io.github.chriswhiteley.graphqlrouter.playground.provider;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class HeadlessProviderTest {
    @Test void providerDoesNotHaveAnHttpServerImplementation() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("io.micronaut.http.server.netty.NettyHttpServer"));
        assertNotNull(new ProviderFactory().graphQL("commerce", "UK"));
    }
}
