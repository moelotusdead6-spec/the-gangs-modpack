import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;

public final class MinotarRestart {
    static final String OLD = "mods/goldclaim-1.0.95.jar";
    static final String OLD_HASH = "d437b1ea0d1b810540c80615d9659b4deaedca090d08f1318748f915ecd3b3dd";
    static final String NEW = "mods/goldclaim-1.0.96.jar";
    static final Path JOURNAL = Path.of("backups", "goldclaim-minotar-1.0.96");
    private static final String PAYLOAD = "/minotar-1.0.96-payload/";

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve("gangs-blood-moon-restart-1.0.81-r4.jar"),
            "fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76");
        HubSeasonFiles.check(root.resolve("fabric-server-launch.jar"),
            "6f921315fe2f570c331ca877d1e815c29b93fdc4ad04ce0f0f5cdf4300710028");
        install(root);
        ChristmasHubRestart.startFabric(root, args);
    }

    static void install(Path root) throws Exception {
        root = root.toAbsolutePath().normalize();
        Path lock = root.resolve("world/session.lock");
        HubSeasonFiles.checkParents(root, lock.getParent());
        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var held = channel.tryLock()) {
            if (held == null) throw new IllegalStateException("World is still running");
            String hash = new String(resource("goldclaim.sha256"), StandardCharsets.US_ASCII).strip();
            Path payload = Files.createTempDirectory("minotar-1.0.96-");
            try {
                Files.createDirectory(payload.resolve("mods"));
                Files.write(payload.resolve(NEW), resource("goldclaim-1.0.96.jar"));
                HubSeasonFiles.install(root, payload, root.resolve(JOURNAL), Map.of(NEW, hash), Map.of(OLD, OLD_HASH));
            } finally {
                Files.deleteIfExists(payload.resolve(NEW));
                Files.deleteIfExists(payload.resolve("mods"));
                Files.deleteIfExists(payload);
            }
        }
        System.out.println("[MinotarRestart] GoldClaim 1.0.96 verified.");
    }

    private static byte[] resource(String name) throws Exception {
        try (var input = MinotarRestart.class.getResourceAsStream(PAYLOAD + name)) {
            if (input == null) throw new IllegalStateException("Missing GoldClaim payload " + name);
            return input.readAllBytes();
        }
    }
}
