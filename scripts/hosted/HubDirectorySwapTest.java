import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class HubDirectorySwapTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Files.createDirectory(root);
        completedSwap(root.resolve("complete"));
        interruptedSwap(root.resolve("interrupted"), false);
        interruptedSwap(root.resolve("after-move"), true);
        rejectsChangedStage(root.resolve("changed"));
        System.out.println("PASS: verified hub backups, restart recovery, and changed-stage rejection.");
    }

    private static void completedSwap(Path root) throws Exception {
        Paths p = setup(root);
        String oldHash = HubDirectorySwap.treeHash(p.current);
        String newHash = HubDirectorySwap.treeHash(p.staged);
        HubDirectorySwap.swap(p.current, p.staged, p.backup, p.journal, newHash);
        require(HubDirectorySwap.treeHash(p.backup).equals(oldHash), "Original hub backup changed");
        require(HubDirectorySwap.treeHash(p.current).equals(newHash), "Candidate hub changed");
        Files.writeString(p.current.resolve("region").resolve("r.0.0.mca"), "live edits");
        HubDirectorySwap.swap(p.current, p.staged, p.backup, p.journal, newHash);
        require(Files.readString(p.current.resolve("region").resolve("r.0.0.mca")).equals("live edits"),
            "Replaying an applied swap overwrote the running hub");
        Files.writeString(p.backup.resolve("region").resolve("r.0.0.mca"), "corrupt backup");
        expectFailure(() -> HubDirectorySwap.swap(p.current, p.staged, p.backup, p.journal, newHash));
    }

    private static void interruptedSwap(Path root, boolean afterMove) throws Exception {
        Paths p = setup(root);
        String oldHash = HubDirectorySwap.treeHash(p.current);
        String newHash = HubDirectorySwap.treeHash(p.staged);
        Files.writeString(p.journal, oldHash + "\n" + newHash + "\n", StandardCharsets.US_ASCII);
        Files.move(p.current, p.backup, StandardCopyOption.ATOMIC_MOVE);
        if (afterMove) {
            Files.move(p.staged, p.current, StandardCopyOption.ATOMIC_MOVE);
            Files.writeString(p.journal.resolveSibling("swap.applied.tmp"), "partial");
        }
        HubDirectorySwap.swap(p.current, p.staged, p.backup, p.journal, newHash);
        require(HubDirectorySwap.treeHash(p.backup).equals(oldHash), "Interrupted swap lost backup");
        require(HubDirectorySwap.treeHash(p.current).equals(newHash), "Interrupted swap lost candidate");
    }

    private static void rejectsChangedStage(Path root) throws Exception {
        Paths p = setup(root);
        String oldHash = HubDirectorySwap.treeHash(p.current);
        String newHash = HubDirectorySwap.treeHash(p.staged);
        Files.writeString(p.staged.resolve("new.txt"), "changed");
        expectFailure(() -> HubDirectorySwap.swap(p.current, p.staged, p.backup, p.journal, newHash));
        require(HubDirectorySwap.treeHash(p.current).equals(oldHash) && !Files.exists(p.backup),
            "Rejected swap modified the old hub");
    }

    private static Paths setup(Path root) throws Exception {
        Files.createDirectory(root);
        Path current = root.resolve("current");
        Path staged = root.resolve("staged");
        Path backup = root.resolve("backup");
        Path journal = root.resolve("swap");
        Files.createDirectories(current.resolve("region"));
        Files.createDirectories(current.resolve("empty"));
        Files.createDirectories(staged.resolve("region"));
        Files.writeString(current.resolve("region").resolve("r.0.0.mca"), "old");
        Files.writeString(current.resolve("data.dat"), "old data");
        Files.writeString(staged.resolve("region").resolve("r.0.0.mca"), "new");
        return new Paths(current, staged, backup, journal);
    }

    private static void expectFailure(Throwing action) throws Exception {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected hub swap to be rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private record Paths(Path current, Path staged, Path backup, Path journal) {}

    private interface Throwing {
        void run() throws Exception;
    }
}
