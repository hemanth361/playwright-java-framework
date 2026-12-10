package framework;

import demo.ShopServer;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Starts the demo shop once per JVM on a free port and shares it across all test classes. */
public final class TestApp {
    private static ShopServer server;

    private TestApp() {}

    public static synchronized String baseUrl() {
        String external = System.getProperty("baseUrl");
        if (external != null && !external.isBlank()) {
            return external;
        }
        if (server == null) {
            try {
                server = new ShopServer(0).start();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        }
        return server.baseUrl();
    }
}
