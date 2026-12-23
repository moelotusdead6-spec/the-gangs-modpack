import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;

public final class CollectionLogRestart {
    static final String PREDECESSOR = "gangs-minotar-restart-1.0.96.jar";
    static final String PREDECESSOR_HASH = "f30aac986de02f6cb26a5b4c905cefe8fdeea79665987b1070e7deeb2ee3e396";
    static final Path PREDECESSOR_APPLIED = Path.of("backups", "goldclaim-minotar-1.0.96", "applied");
    static final String OLD = "mods/goldclaim-1.0.96.jar";
    static final String OLD_HASH = "11dcad45e8ed4afeecb2f17d491a442df079a49a0949cf1c4baf42ad1a2191d1";
    static final String NEW = "mods/goldclaim-1.0.97.jar";
    static final Path JOURNAL = Path.of("backups", "goldclaim-collection-log-1.0.97");
    private static final String PAYLOAD = "/collection-log-1.0.97-payload/";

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
        // Minotar is replayed only before it has applied; afterwards its 1.0.96 jar is gone by design.
        if (!Files.exists(root.resolve(PREDECESSOR_APPLIED), LinkOption.NOFOLLOW_LINKS)) {
            HubSeasonFiles.check(root.resolve(PREDECESSOR), PREDECESSOR_HASH);
            MinotarRestart.install(root);
        }
        Path lock = root.resolve("world/session.lock");
        HubSeasonFiles.checkParents(root, lock.getParent());
        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var held = channel.tryLock()) {
            if (held == null) throw new IllegalStateException("World is still running");
            String hash = new String(resource("goldclaim.sha256"), StandardCharsets.US_ASCII).strip();
            Path payload = Files.createTempDirectory("collection-log-1.0.97-");
            try {
                Files.createDirectory(payload.resolve("mods"));
                Files.write(payload.resolve(NEW), resource("goldclaim-1.0.97.jar"));
                HubSeasonFiles.install(root, payload, root.resolve(JOURNAL), Map.of(NEW, hash), Map.of(OLD, OLD_HASH));
            } finally {
                Files.deleteIfExists(payload.resolve(NEW));
                Files.deleteIfExists(payload.resolve("mods"));
                Files.deleteIfExists(payload);
            }
        }
        System.out.println("[CollectionLogRestart] GoldClaim 1.0.97 verified.");
    }

    private static byte[] resource(String name) throws Exception {
        try (var input = CollectionLogRestart.class.getResourceAsStream(PAYLOAD + name)) {
            if (input == null) throw new IllegalStateException("Missing GoldClaim payload " + name);
            return input.readAllBytes();
        }
    }
}
