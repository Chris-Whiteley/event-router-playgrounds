package example.server;
import io.micronaut.runtime.Micronaut;
/** Headless application: deliberately no HTTP server dependency. */
public class Application {
    public static void main(String[] args) throws InterruptedException {
        Micronaut.build(args).mainClass(Application.class).start();
        new java.util.concurrent.CountDownLatch(1).await();
    }
}
