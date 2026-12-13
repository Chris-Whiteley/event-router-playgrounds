package io.github.chriswhiteley.graphqlrouter.playground.provider;
import io.micronaut.runtime.Micronaut;
/** Headless application: deliberately no HTTP server dependency. */
public class Application {
    public static void main(String[] args) throws InterruptedException {
        Micronaut.build(args).mainClass(Application.class).start();
        new java.util.concurrent.CountDownLatch(1).await();
    }
}
