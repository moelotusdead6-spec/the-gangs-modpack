import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

public final class HubSeasonFilesTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Files.createDirectory(root);
        roundTrip(root.resolve("complete"));
        interrupted(root.resolve("interrupted"));
        conflict(root.resolve("conflict"));
        rejectsUnexpectedTemporary(root.resolve("unexpected-temporary"));
        System.out.println("PASS: seasonal payload installation preserves originals and recovers from interruption.");
    }

    private static void roundTrip(Path root) throws Exception {
        Fixture f = setup(root);
        HubSeasonFiles.preflight(root, f.payload, f.journal, f.additions, f.replaced);
        require(!Files.exists(f.journal), "File preflight created a journal");
        HubSeasonFiles.install(root, f.payload, f.journal, f.additions, f.replaced);
        require(Files.readString(root.resolve("mods/new.jar")).equals("new mod"), "New mod missing");
        require(!Files.exists(root.resolve("mods/old.jar")), "Old mod remains");
        require(Files.readString(f.journal.resolve("originals/mods/old.jar")).equals("old mod"), "Backup missing");
        HubSeasonFiles.install(root, f.payload, f.journal, f.additions, f.replaced);
        Files.writeString(root.resolve("config/new.json"), "unexpected change");
        expectFailure(() -> HubSeasonFiles.install(root, f.payload, f.journal, f.additions, f.replaced));
        require(Files.readString(root.resolve("config/new.json")).equals("unexpected change"),
            "Replay overwrote a changed file");
    }

    private static void interrupted(Path root) throws Exception {
        Fixture f = setup(root);
        Files.createDirectories(f.journal.resolve("originals/mods"));
        StringBuilder started = new StringBuilder("Seasonal files installed.\n");
        new java.util.TreeMap<>(f.additions).forEach((name, hash) ->
            started.append("+ ").append(name).append(' ').append(hash).append('\n'));
        new java.util.TreeMap<>(f.replaced).forEach((name, hash) ->
            started.append("- ").append(name).append(' ').append(hash).append('\n'));
        Files.writeString(f.journal.resolve("started"), started);
        Files.copy(root.resolve("mods/old.jar"), f.journal.resolve("originals/mods/old.jar"));
        Files.writeString(root.resolve("mods/new.jar"), "new mod");
        Files.createDirectories(root.resolve("config"));
        Files.writeString(root.resolve("config/new.json.christmas.tmp"), "partial");
        HubSeasonFiles.install(root, f.payload, f.journal, f.additions, f.replaced);
        require(Files.readString(root.resolve("config/new.json")).equals("new config"), "Recovery failed");
        require(!Files.exists(root.resolve("mods/old.jar")), "Old mod survived recovery");
        require(Files.readString(f.journal.resolve("originals/mods/old.jar")).equals("old mod"), "Backup changed");
    }

    private static void conflict(Path root) throws Exception {
        Fixture f = setup(root);
        Files.createDirectories(root.resolve("config"));
        Files.writeString(root.resolve("config/new.json"), "unrelated");
        expectFailure(() -> HubSeasonFiles.install(root, f.payload, f.journal, f.additions, f.replaced));
        require(Files.readString(root.resolve("mods/old.jar")).equals("old mod"), "Conflict removed original");
        require(!Files.exists(root.resolve("mods/new.jar")), "Conflict installed a partial update");
        expectFailure(() -> HubSeasonFiles.install(root, f.payload, f.journal,
            Map.of("../escape", hash("new mod")), f.replaced));
    }

    private static void rejectsUnexpectedTemporary(Path root) throws Exception {
        Fixture f = setup(root);
        Files.writeString(root.resolve("mods/new.jar.christmas.tmp"), "unrelated");
        expectFailure(() -> HubSeasonFiles.install(root, f.payload, f.journal, f.additions, f.replaced));
        require(Files.readString(root.resolve("mods/new.jar.christmas.tmp")).equals("unrelated"),
            "Pre-existing temporary file was overwritten");
        require(Files.readString(root.resolve("mods/old.jar")).equals("old mod"), "Original mod changed");
    }

    private static Fixture setup(Path root) throws Exception {
        Files.createDirectories(root.resolve("mods"));
        Path payload = root.resolve("payload");
        Path journal = root.resolve("backups/seasonal-files");
        Files.createDirectories(payload.resolve("mods"));
        Files.createDirectories(payload.resolve("config"));
        Files.writeString(root.resolve("mods/old.jar"), "old mod");
        Files.writeString(payload.resolve("mods/new.jar"), "new mod");
        Files.writeString(payload.resolve("config/new.json"), "new config");
        return new Fixture(payload, journal, Map.of("mods/new.jar", hash("new mod"),
            "config/new.json", hash("new config")), Map.of("mods/old.jar", hash("old mod")));
    }

    private static String hash(String value) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    private static void expectFailure(Action action) throws Exception {
        try {
            action.run();
        } catch (IllegalStateException | IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Expected seasonal file installation to fail");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private record Fixture(Path payload, Path journal, Map<String, String> additions, Map<String, String> replaced) {}
    private interface Action { void run() throws Exception; }
}
