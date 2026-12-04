import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class HubSeasonArchiveTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Files.createDirectory(root);
        Path archive = root.resolve("payload.zip");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            entry(zip, "hub/region.mca", "world");
            entry(zip, "files/mods/new.jar", "mod");
            entry(zip, "hub/empty/", "");
        }
        Map<String, String> entries = Map.of("hub/region.mca", hash("world"),
            "files/mods/new.jar", hash("mod"), "hub/empty/", "directory");
        String archiveHash = hash(Files.readAllBytes(archive));
        Path payload = root.resolve("payload");
        HubSeasonArchive.extract(root, archive, archiveHash, payload, entries, false);
        require(Files.readString(payload.resolve("hub/region.mca")).equals("world"), "Hub not extracted");
        require(Files.isDirectory(payload.resolve("hub/empty")), "Empty hub directory was not preserved");
        require(Files.readString(payload.resolve("files/mods/new.jar")).equals("mod"), "Mod not extracted");
        Files.delete(payload.resolve("files/mods/new.jar"));
        Files.writeString(payload.resolve("files/mods/new.jar.extract.tmp"), "partial");
        HubSeasonArchive.extract(root, archive, archiveHash, payload, entries, false);
        require(Files.readString(payload.resolve("files/mods/new.jar")).equals("mod"), "Extraction did not recover");
        Files.move(payload.resolve("hub"), root.resolve("installed-hub"));
        HubSeasonArchive.extract(root, archive, archiveHash, payload, entries, true);
        require(!Files.exists(payload.resolve("hub")), "Replay recreated consumed hub");
        expectFailure(() -> HubSeasonArchive.extract(root, archive, hash("wrong"), payload, entries, true));
        expectFailure(() -> HubSeasonArchive.extract(root, archive, archiveHash, root.resolve("bad"),
            Map.of("hub/region.mca", hash("world")), false));
        System.out.println("PASS: payload extraction checks archive, entries and interrupted recovery.");
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String hash(String value) throws Exception {
        return hash(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String hash(byte[] value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    }

    private static void expectFailure(Action action) throws Exception {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected payload extraction to fail");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private interface Action { void run() throws Exception; }
}
