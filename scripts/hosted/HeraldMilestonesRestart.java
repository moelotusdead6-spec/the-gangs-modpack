import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;

public final class HeraldMilestonesRestart {
    static final String PREDECESSOR = "gangs-collection-log-restart-1.0.97.jar";
    static final String PREDECESSOR_HASH = "6a0a1807281aa27a235c3e8af133c63d1d8dabf2d897ba3dc9d7a55d69d10158";
    static final Path PREDECESSOR_APPLIED = Path.of("backups", "goldclaim-collection-log-1.0.97", "applied");
    static final String OLD = "mods/goldclaim-1.0.97.jar";
    static final String OLD_HASH = "8ae999af89900b56d1deb587f0b926bfa74034d70f587ec433f4b2e51a807ef8";
    static final String NEW = "mods/goldclaim-1.0.98.jar";
    static final Path JOURNAL = Path.of("backups", "goldclaim-herald-milestones-1.0.98");
    private static final String PAYLOAD = "/herald-milestones-1.0.98-payload/";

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
        // 1.0.97 is replayed only before it has applied; afterwards its 1.0.96 jar is gone by design.
        if (!Files.exists(root.resolve(PREDECESSOR_APPLIED), LinkOption.NOFOLLOW_LINKS)) {
            HubSeasonFiles.check(root.resolve(PREDECESSOR), PREDECESSOR_HASH);
            CollectionLogRestart.install(root);
        }
        Path lock = root.resolve("world/session.lock");
        HubSeasonFiles.checkParents(root, lock.getParent());
        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var held = channel.tryLock()) {
            if (held == null) throw new IllegalStateException("World is still running");
            String hash = new String(resource("goldclaim.sha256"), StandardCharsets.US_ASCII).strip();
            Path payload = Files.createTempDirectory("herald-milestones-1.0.98-");
            try {
                Files.createDirectory(payload.resolve("mods"));
                Files.write(payload.resolve(NEW), resource("goldclaim-1.0.98.jar"));
                HubSeasonFiles.install(root, payload, root.resolve(JOURNAL), Map.of(NEW, hash), Map.of(OLD, OLD_HASH));
            } finally {
                Files.deleteIfExists(payload.resolve(NEW));
                Files.deleteIfExists(payload.resolve("mods"));
                Files.deleteIfExists(payload);
            }
        }
        System.out.println("[HeraldMilestonesRestart] GoldClaim 1.0.98 verified.");
    }

    private static byte[] resource(String name) throws Exception {
        try (var input = HeraldMilestonesRestart.class.getResourceAsStream(PAYLOAD + name)) {
            if (input == null) throw new IllegalStateException("Missing GoldClaim payload " + name);
            return input.readAllBytes();
        }
    }
}
