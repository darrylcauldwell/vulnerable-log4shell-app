import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Downloads a file and keeps it only when its SHA-256 is the one given:
 * {@code java Fetch.java <url> <file> <sha256>}. The JDK image has no curl or wget, and the
 * build needs nothing else, so the two Log4j jars are fetched with the JDK itself.
 */
public final class Fetch {
    private Fetch() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("usage: java Fetch.java <url> <file> <sha256>");
            System.exit(2);
        }
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        HttpResponse<byte[]> response =
                client.send(HttpRequest.newBuilder(URI.create(args[0])).build(), HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            System.err.println(args[0] + " answered HTTP " + response.statusCode());
            System.exit(1);
        }
        String sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(response.body()));
        if (!sha256.equalsIgnoreCase(args[2])) {
            System.err.println(args[0] + " has SHA-256 " + sha256 + ", not " + args[2]);
            System.exit(1);
        }
        Files.write(Path.of(args[1]), response.body());
        System.out.println(args[1] + " " + sha256);
    }
}
