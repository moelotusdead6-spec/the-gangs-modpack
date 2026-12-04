import java.nio.file.Files;
import java.nio.file.Path;

public final class HubDirectoryCopyTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Files.createDirectory(root);
        Path source = root.resolve("source");
        Path stage = root.resolve("stage");
        Path scratch = root.resolve("scratch");
        Files.createDirectories(source.resolve("region"));
        Files.createDirectories(source.resolve("empty"));
        Files.writeString(source.resolve("region").resolve("r.0.0.mca"), "old world data");
        Files.writeString(source.resolve("metadata"), "metadata");
        String hash = HubDirectorySwap.treeHash(source);
        Files.createDirectories(stage.resolve("region"));
        Files.writeString(stage.resolve("metadata"), "metadata");
        HubDirectoryCopy.copy(source, stage, scratch, hash);
        require(HubDirectorySwap.treeHash(stage).equals(hash), "Resumed copy is not identical");
        HubDirectoryCopy.copy(source, stage, scratch, hash);
        Files.writeString(stage.resolve("metadata"), "conflict");
        try {
            HubDirectoryCopy.copy(source, stage, scratch, hash);
        } catch (IllegalStateException expected) {
            require(Files.readString(source.resolve("metadata")).equals("metadata"), "Original backup changed");
            System.out.println("PASS: verified, resumable hub copy rejects conflicts without changing source.");
            return;
        }
        throw new AssertionError("Conflicting staged copy was not rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
