import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class HubAtomicFileUpdateTest {
    private static final HubAtomicFileUpdate.Transform APPEND =
        original -> (new String(original, StandardCharsets.UTF_8) + " updated").getBytes(StandardCharsets.UTF_8);

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Files.createDirectory(root);
        completed(root.resolve("complete"));
        interrupted(root.resolve("backup-only"), false);
        interrupted(root.resolve("target-written"), true);
        changed(root.resolve("changed"));
        System.out.println("PASS: file backup, interrupted-update recovery, and conflicting-edit rejection.");
    }

    private static void completed(Path root) throws Exception {
        Files.createDirectory(root);
        Path target = root.resolve("config");
        Path journal = root.resolve("journal");
        Files.writeString(target, "original");
        HubAtomicFileUpdate.update(target, journal, APPEND);
        require(Files.readString(target).equals("original updated"), "Update failed");
        require(Files.readString(journal.resolve("original")).equals("original"), "Backup failed");
        Files.writeString(target, "later change");
        HubAtomicFileUpdate.update(target, journal, APPEND);
        require(Files.readString(target).equals("later change"), "Replay overwrote later changes");
        Files.writeString(journal.resolve("original"), "corrupt backup");
        try {
            HubAtomicFileUpdate.update(target, journal, APPEND);
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Corrupt file backup was not rejected");
    }

    private static void interrupted(Path root, boolean targetWritten) throws Exception {
        Files.createDirectory(root);
        Path target = root.resolve("config");
        Path journal = root.resolve("journal");
        Files.createDirectory(journal);
        Files.writeString(journal.resolve("original"), "original");
        if (targetWritten) {
            Files.writeString(journal.resolve("updated"), "original updated");
            Files.writeString(target, "original updated");
            Files.writeString(journal.resolve("applied.holiday.tmp"), "partial");
        } else {
            Files.writeString(target, "original");
            Files.writeString(journal.resolve("updated.holiday.tmp"), "partial");
        }
        HubAtomicFileUpdate.update(target, journal, APPEND);
        require(Files.readString(target).equals("original updated"), "Interrupted update failed");
    }

    private static void changed(Path root) throws Exception {
        Files.createDirectory(root);
        Path target = root.resolve("config");
        Path journal = root.resolve("journal");
        Files.createDirectory(journal);
        Files.writeString(journal.resolve("original"), "original");
        Files.writeString(target, "unexpected");
        try {
            HubAtomicFileUpdate.update(target, journal, APPEND);
        } catch (IllegalStateException expected) {
            require(Files.readString(target).equals("unexpected"), "Conflicting file was overwritten");
            return;
        }
        throw new AssertionError("Conflicting update was not rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
