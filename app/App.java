import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LoggerContext;

/**
 * Answers every request with the log4j-core version it runs, and logs the request's User-Agent
 * through Log4j 2. That log line is the vulnerability: log4j-core before 2.15.0 resolves a
 * {@code ${jndi:...}} lookup in a logged value (CVE-2021-44228), and 2.17.1 does not.
 */
public final class App {
    private static final Logger LOG = LogManager.getLogger(App.class);

    private App() {
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", exchange -> answer(exchange, "ok\n"));
        server.createContext("/", App::greet);
        server.start();
        LOG.info("listening on {} with log4j-core {}", port, coreVersion());
    }

    private static void greet(HttpExchange exchange) throws IOException {
        String agent = exchange.getRequestHeaders().getFirst("User-Agent");
        LOG.info("{} {} from {}", exchange.getRequestMethod(), exchange.getRequestURI().getPath(), agent);
        answer(exchange, "log4j-core " + coreVersion() + "\n");
    }

    private static void answer(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String coreVersion() {
        String version = LoggerContext.class.getPackage().getImplementationVersion();
        return version == null ? "unknown" : version;
    }
}
