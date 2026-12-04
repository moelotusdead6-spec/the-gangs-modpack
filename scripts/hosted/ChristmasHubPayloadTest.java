import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

public final class ChristmasHubPayloadTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        Files.createDirectory(root);
        Path archive = Path.of(args[1]).toAbsolutePath();
        Properties manifest = new Properties();
        try (InputStream input = ChristmasHubRestart.class.getResourceAsStream(
                "/christmas-hub-2026-payload/manifest.properties")) {
            if (input == null) throw new AssertionError("Missing packaged manifest");
            manifest.load(input);
        }
        Map<String, String> entries = new TreeMap<>();
        for (String key : manifest.stringPropertyNames()) {
            if (key.startsWith("entry.")) entries.put(key.substring(6), manifest.getProperty(key));
        }
        Path payload = root.resolve("payload");
        HubSeasonArchive.extract(root, archive, manifest.getProperty("archive.sha256"), payload, entries, false);
        if (!HubDirectorySwap.treeHash(payload.resolve("hub")).equals(manifest.getProperty("hub.sha256"))) {
            throw new AssertionError("Extracted hub differs from packaged hub");
        }
        Files.move(payload.resolve("hub"), root.resolve("installed-hub"));
        HubSeasonArchive.extract(root, archive, manifest.getProperty("archive.sha256"), payload, entries, true);
        if (Files.exists(payload.resolve("hub"))) throw new AssertionError("Replay recreated the consumed hub");
        System.out.println("PASS: actual private archive extracted with the exact hub tree and survived replay.");
    }
}
