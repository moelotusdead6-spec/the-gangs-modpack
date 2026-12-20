import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;

public final class FirstKillRestart {
    static final String OLD = "mods/goldclaim-1.0.94.jar";
    static final String OLD_HASH = "ced5d76b69c2efbee9fe2fe2ddb263cae3fd4e51eae32fcec4d17d9ee62a466d";
    static final String NEW = "mods/goldclaim-1.0.95.jar";
    static final Path JOURNAL = Path.of("backups", "goldclaim-first-kill-1.0.95");
    private static final String PAYLOAD = "/first-kill-1.0.95-payload/";
    private static final String HELPER = "gangs-blood-moon-restart-1.0.81-r4.jar";
    private static final String HELPER_HASH = "fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76";

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve(HELPER), HELPER_HASH);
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
            Path payload = Files.createTempDirectory("first-kill-1.0.95-");
            try {
                Files.createDirectory(payload.resolve("mods"));
                Files.write(payload.resolve(NEW), resource("goldclaim-1.0.95.jar"));
                HubSeasonFiles.install(root, payload, root.resolve(JOURNAL), Map.of(NEW, hash), Map.of(OLD, OLD_HASH));
            } finally {
                Files.deleteIfExists(payload.resolve(NEW));
                Files.deleteIfExists(payload.resolve("mods"));
                Files.deleteIfExists(payload);
            }
        }
        System.out.println("[FirstKillRestart] GoldClaim 1.0.95 verified.");
    }

    private static byte[] resource(String name) throws Exception {
        try (var input = FirstKillRestart.class.getResourceAsStream(PAYLOAD + name)) {
            if (input == null) throw new IllegalStateException("Missing GoldClaim payload " + name);
            return input.readAllBytes();
        }
    }
}
