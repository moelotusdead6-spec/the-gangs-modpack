import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class FirstKillRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(root.resolve("mods"));
        Files.createDirectories(root.resolve("world"));
        Path lockPath = Files.createFile(root.resolve("world/session.lock"));
        Path old = root.resolve(FirstKillRestart.OLD);
        Path next = root.resolve(FirstKillRestart.NEW);
        Files.writeString(old, "not the pinned predecessor");
        rejects(root);
        if (Files.exists(next) || Files.exists(root.resolve(FirstKillRestart.JOURNAL))) {
            throw new AssertionError("Wrong predecessor changed the install");
        }
        Files.copy(Path.of(args[1]), old, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        try (var channel = FileChannel.open(lockPath, StandardOpenOption.WRITE); var held = channel.lock()) {
            rejects(root);
        }
        HubSeasonFiles.check(old, FirstKillRestart.OLD_HASH);
        if (Files.exists(next)) throw new AssertionError("Locked world was modified");

        FirstKillRestart.install(root);
        FirstKillRestart.install(root);
        HubSeasonFiles.check(next, args[2]);
        HubSeasonFiles.check(root.resolve(FirstKillRestart.JOURNAL).resolve("originals").resolve(FirstKillRestart.OLD),
            FirstKillRestart.OLD_HASH);
        if (Files.exists(old)) throw new AssertionError("Previous GoldClaim still enabled");
        System.out.println("PASS: bad predecessor and locked world refused; pinned replacement, backup, and replay verified.");
    }

    private static void rejects(Path root) throws Exception {
        try {
            FirstKillRestart.install(root);
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected install rejection");
    }
}
