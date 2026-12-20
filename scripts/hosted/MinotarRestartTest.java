import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class MinotarRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(root.resolve("mods"));
        Files.createDirectories(root.resolve("world"));
        Path lockPath = Files.createFile(root.resolve("world/session.lock"));
        Path old = root.resolve(MinotarRestart.OLD);
        Path next = root.resolve(MinotarRestart.NEW);
        Path journal = root.resolve(MinotarRestart.JOURNAL);
        Files.writeString(old, "not the pinned predecessor");
        rejects(root, "Unexpected SHA-256:");
        if (Files.exists(next) || Files.exists(journal)) {
            throw new AssertionError("Wrong predecessor changed the install");
        }
        Files.copy(Path.of(args[1]), old, StandardCopyOption.REPLACE_EXISTING);
        try (var channel = FileChannel.open(lockPath, StandardOpenOption.WRITE); var held = channel.lock()) {
            rejects(root, null);
        }
        HubSeasonFiles.check(old, MinotarRestart.OLD_HASH);
        if (Files.exists(next) || Files.exists(journal)) throw new AssertionError("Locked world was modified");

        MinotarRestart.install(root);
        MinotarRestart.install(root);
        HubSeasonFiles.check(next, args[2]);
        HubSeasonFiles.check(journal.resolve("originals").resolve(MinotarRestart.OLD), MinotarRestart.OLD_HASH);
        if (Files.exists(old)) throw new AssertionError("Previous GoldClaim still enabled");
        System.out.println("PASS: wrong hash and locked world refused; pinned replacement, backup, and replay verified.");
    }

    private static void rejects(Path root, String message) throws Exception {
        try {
            MinotarRestart.install(root);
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
