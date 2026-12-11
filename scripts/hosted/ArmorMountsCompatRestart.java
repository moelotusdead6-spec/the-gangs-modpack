import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class ArmorMountsCompatRestart {
    static final String PREDECESSOR = "gangs-armor-claims-restart-1.0.1.jar";
    static final String PREDECESSOR_HASH = "904cf3e662bbd7d64970c513901d89aa51dc12733195a3bf7829537133abb03c";
    static final ArmorClaimsRestart.Mod MOD = new ArmorClaimsRestart.Mod(
        "gangsmounts", "gangsmounts-1.0.3.jar", "gangsmounts-1.0.4.jar",
        "db6bad365c14b6a1af30e431ba016fdf9c56dda94d751e0311f6466d16e79f34",
        "b573071100667854d255558d935580f7fbf768a94525c46625218404b36a76ea");

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve(PREDECESSOR), PREDECESSOR_HASH);
        install(root, payload());
        ArmorClaimsRestart.main(args);
    }

    static void install(Path root, byte[] bytes) throws Exception {
        if (!EventLootRestart.sha256(bytes).equals(MOD.newHash())) {
            throw new IllegalStateException("Corrupt Mounts compatibility payload");
        }
        Path world = root.resolve("world");
        HubSeasonFiles.checkParents(root, world);
        Path lockFile = world.resolve("session.lock");
        if (!Files.isRegularFile(lockFile, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing or invalid world lock");
        }
        try (var channel = FileChannel.open(lockFile, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            ArmorClaimsRestart.checkMod(root, MOD);
            Path journal = root.resolve(ArmorClaimsRestart.JOURNAL).resolve(MOD.id());
            Path marker = journal.resolve("APPLIED.txt");
            if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) return;
            Path old = root.resolve("mods").resolve(MOD.oldName());
            Path target = root.resolve("mods").resolve(MOD.newName());
            Path backup = journal.resolve(MOD.oldName());
            if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) write(backup, Files.readAllBytes(old), MOD.oldHash());
            if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) write(target, bytes, MOD.newHash());
            Files.deleteIfExists(old);
            byte[] completed = MOD.marker().getBytes(StandardCharsets.US_ASCII);
            write(marker, completed, EventLootRestart.sha256(completed));
            ArmorClaimsRestart.checkMod(root, MOD);
            System.out.println("[ArmorMountsCompatRestart] Mounts 1.0.4 installed; armour/claims/event bundle preserved.");
        }
    }

    static byte[] payload() throws Exception {
        try (InputStream input = ArmorMountsCompatRestart.class.getResourceAsStream(
                "/armor-mounts-compat-1.0.0-payload/" + MOD.newName())) {
            if (input == null) throw new IllegalStateException("Missing Mounts compatibility payload");
            return input.readAllBytes();
        }
    }

    private static void write(Path target, byte[] bytes, String hash) throws Exception {
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "armor-mounts-", ".tmp");
        try {
            Files.write(temp, bytes);
            HubSeasonFiles.check(temp, hash);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            HubSeasonFiles.check(target, hash);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
