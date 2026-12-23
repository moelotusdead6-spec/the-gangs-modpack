import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class CollectionLogRestartTest {
    public static void main(String[] args) throws Exception {
        Path base = Path.of(args[0]).toAbsolutePath();
        Path predecessorJar = Path.of(args[1]);
        Path goldclaim95 = Path.of(args[2]);
        String newHash = args[3];

        // Live already on 1.0.96: Minotar must not be replayed.
        Path applied = fixture(base.resolve("applied"), predecessorJar);
        Files.copy(goldclaim95, applied.resolve(MinotarRestart.OLD));
        MinotarRestart.install(applied);
        Files.delete(applied.resolve(CollectionLogRestart.PREDECESSOR));
        Path old = applied.resolve(CollectionLogRestart.OLD);
        Path moved = applied.resolve("goldclaim-1.0.96.jar.keep");
        Files.move(old, moved);
        Files.writeString(old, "not the pinned predecessor");
        rejects(applied, "Unexpected SHA-256:");
        if (Files.exists(applied.resolve(CollectionLogRestart.NEW)) || Files.exists(applied.resolve(CollectionLogRestart.JOURNAL))) {
            throw new AssertionError("Wrong predecessor changed the install");
        }
        Files.move(moved, old, StandardCopyOption.REPLACE_EXISTING);
        try (var channel = FileChannel.open(applied.resolve("world/session.lock"), StandardOpenOption.WRITE);
             var held = channel.lock()) {
            rejects(applied, null);
        }
        if (Files.exists(applied.resolve(CollectionLogRestart.NEW))) throw new AssertionError("Locked world was modified");
        CollectionLogRestart.install(applied);
        CollectionLogRestart.install(applied);
        verify(applied, newHash);

        // Minotar armed but never booted: it applies first, then 1.0.97 replaces it.
        Path pending = fixture(base.resolve("pending"), predecessorJar);
        Files.copy(goldclaim95, pending.resolve(MinotarRestart.OLD));
        CollectionLogRestart.install(pending);
        CollectionLogRestart.install(pending);
        verify(pending, newHash);
        HubSeasonFiles.check(pending.resolve(MinotarRestart.JOURNAL).resolve("originals").resolve(MinotarRestart.OLD),
            MinotarRestart.OLD_HASH);
        if (Files.exists(pending.resolve(MinotarRestart.OLD))) throw new AssertionError("GoldClaim 1.0.95 still enabled");
        System.out.println("PASS: wrong hash and locked world refused; applied and pending Minotar chains reach "
            + "GoldClaim 1.0.97 with a verified 1.0.96 backup and idempotent replay.");
    }

    private static Path fixture(Path root, Path predecessorJar) throws Exception {
        Files.createDirectories(root.resolve("mods"));
        Files.createDirectories(root.resolve("world"));
        Files.createFile(root.resolve("world/session.lock"));
        Files.copy(predecessorJar, root.resolve(CollectionLogRestart.PREDECESSOR));
        return root;
    }

    private static void verify(Path root, String newHash) throws Exception {
        HubSeasonFiles.check(root.resolve(CollectionLogRestart.NEW), newHash);
        HubSeasonFiles.check(root.resolve(CollectionLogRestart.JOURNAL).resolve("originals").resolve(CollectionLogRestart.OLD),
            CollectionLogRestart.OLD_HASH);
        if (Files.exists(root.resolve(CollectionLogRestart.OLD))) throw new AssertionError("GoldClaim 1.0.96 still enabled");
    }

    private static void rejects(Path root, String message) throws Exception {
        try {
            CollectionLogRestart.install(root);
        } catch (java.nio.channels.OverlappingFileLockException expected) {
            if (message == null) return;
            throw expected;
        } catch (IllegalStateException expected) {
            if (message != null && expected.getMessage().startsWith(message)) return;
            throw expected;
        }
        throw new AssertionError("Expected install rejection");
    }
}
