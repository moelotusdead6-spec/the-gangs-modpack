import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class ChristmasHubRestoreRestart {
    private static final String FABRIC_HASH = "6f921315fe2f570c331ca877d1e815c29b93fdc4ad04ce0f0f5cdf4300710028";

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        byte[] holiday = resource("holiday-hub.json",
            "74447c1b122e7b25e58d7e9ccfb7c4359e96233042892613c17bd6da975b1281");
        byte[] original = resource("original-hub.json",
            "e24c8a7470f950e91deea610792a46997b7f666e6e5f04b05bf76fcdb4a48220");
        for (String directory : new String[] {
                "backups/christmas-hub", "world", "world/data", "world/dimensions/gangs",
                "config", "config/paxi/datapacks", "mods" }) {
            HubSeasonFiles.checkParents(root, root.resolve(directory));
        }
        Path worldLock = root.resolve(Path.of("world", "session.lock"));
        if (!Files.isRegularFile(worldLock, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing or invalid world lock");
        }
        try (var channel = FileChannel.open(worldLock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            HubSeasonFiles.check(root.resolve("fabric-server-launch.jar"), FABRIC_HASH);
            HubSeasonRestore.restore(root, holiday, original);
            System.out.println("[ChristmasHubRestoreRestart] Original hub restored; seasonal hub retained.");
        }
        ChristmasHubRestart.startFabric(root, args);
    }

    private static byte[] resource(String name, String expected) throws Exception {
        byte[] bytes;
        try (InputStream input = ChristmasHubRestoreRestart.class.getResourceAsStream(
                "/christmas-hub-2026-restore/" + name)) {
            if (input == null) throw new IllegalStateException("Missing restoration resource: " + name);
            bytes = input.readNBytes(65537);
        }
        String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        if (bytes.length > 65536 || !expected.equals(actual)) {
            throw new IllegalStateException("Invalid restoration resource: " + name);
        }
        return bytes;
    }
}
