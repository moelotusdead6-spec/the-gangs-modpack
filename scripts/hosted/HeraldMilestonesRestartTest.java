import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class HeraldMilestonesRestartTest {
    public static void main(String[] args) throws Exception {
        Path base = Path.of(args[0]).toAbsolutePath();
        Path predecessorJar = Path.of(args[1]);
        Path minotarJar = Path.of(args[2]);
        Path goldclaim95 = Path.of(args[3]);
        String newHash = args[4];

        // Live already on 1.0.97: the Collection Log launcher must not be replayed.
        Path applied = fixture(base.resolve("applied"), predecessorJar, minotarJar);
        Files.copy(goldclaim95, applied.resolve(MinotarRestart.OLD));
        CollectionLogRestart.install(applied);
        Files.delete(applied.resolve(HeraldMilestonesRestart.PREDECESSOR));
        Files.delete(applied.resolve(CollectionLogRestart.PREDECESSOR));
        Path old = applied.resolve(HeraldMilestonesRestart.OLD);
        Path moved = applied.resolve("goldclaim-1.0.97.jar.keep");
        Files.move(old, moved);
        Files.writeString(old, "not the pinned predecessor");
        rejects(applied, "Unexpected SHA-256:");
        if (Files.exists(applied.resolve(HeraldMilestonesRestart.NEW))
                || Files.exists(applied.resolve(HeraldMilestonesRestart.JOURNAL))) {
            throw new AssertionError("Wrong predecessor changed the install");
        }
        Files.move(moved, old, StandardCopyOption.REPLACE_EXISTING);
        try (var channel = FileChannel.open(applied.resolve("world/session.lock"), StandardOpenOption.WRITE);
             var held = channel.lock()) {
            rejects(applied, null);
        }
        if (Files.exists(applied.resolve(HeraldMilestonesRestart.NEW))) throw new AssertionError("Locked world was modified");
        HeraldMilestonesRestart.install(applied);
        HeraldMilestonesRestart.install(applied);
        verify(applied, newHash);

        // 1.0.97 armed but never booted: Minotar and 1.0.97 apply first, then 1.0.98 replaces it.
        Path pending = fixture(base.resolve("pending"), predecessorJar, minotarJar);
        Files.copy(goldclaim95, pending.resolve(MinotarRestart.OLD));
        HeraldMilestonesRestart.install(pending);
        HeraldMilestonesRestart.install(pending);
        verify(pending, newHash);
        if (Files.exists(pending.resolve(MinotarRestart.OLD)) || Files.exists(pending.resolve(CollectionLogRestart.OLD))) {
            throw new AssertionError("An older GoldClaim is still enabled");
        }
        System.out.println("PASS: wrong hash and locked world refused; applied and pending 1.0.97 chains reach "
            + "GoldClaim 1.0.98 with a verified 1.0.97 backup and idempotent replay.");
    }

    private static Path fixture(Path root, Path predecessorJar, Path minotarJar) throws Exception {
        Files.createDirectories(root.resolve("mods"));
        Files.createDirectories(root.resolve("world"));
        Files.createFile(root.resolve("world/session.lock"));
        Files.copy(predecessorJar, root.resolve(HeraldMilestonesRestart.PREDECESSOR));
        Files.copy(minotarJar, root.resolve(CollectionLogRestart.PREDECESSOR));
        return root;
    }

    private static void verify(Path root, String newHash) throws Exception {
        HubSeasonFiles.check(root.resolve(HeraldMilestonesRestart.NEW), newHash);
        HubSeasonFiles.check(root.resolve(HeraldMilestonesRestart.JOURNAL).resolve("originals")
            .resolve(HeraldMilestonesRestart.OLD), HeraldMilestonesRestart.OLD_HASH);
        if (Files.exists(root.resolve(HeraldMilestonesRestart.OLD))) throw new AssertionError("GoldClaim 1.0.97 still enabled");
    }

    private static void rejects(Path root, String message) throws Exception {
        try {
            HeraldMilestonesRestart.install(root);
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
