import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.TreeMap;
import java.util.jar.JarFile;

public final class ArmorPersistenceRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("world/data"));
        Files.createDirectories(root.resolve("mods"));
        Files.createFile(root.resolve("world/session.lock"));
        Path visibility = root.resolve("world/data/gangscosmetics_armor_visibility.dat");
        Files.writeString(visibility, "existing player choices");
        var gold = ArmorClaimsRestart.MODS.get(0);
        Path goldJournal = root.resolve(ArmorClaimsRestart.JOURNAL).resolve(gold.id());
        Files.createDirectories(goldJournal);
        Files.copy(Path.of(args[1]), goldJournal.resolve(gold.oldName()));
        Files.writeString(goldJournal.resolve("APPLIED.txt"), gold.marker(), StandardCharsets.US_ASCII);
        Files.copy(Path.of(args[2]), root.resolve("mods").resolve(gold.newName()));
        Path prior = root.resolve(ArmorVisibilityFixRestart.JOURNAL);
        Files.createDirectories(prior.resolve("originals/mods"));
        Files.copy(Path.of(args[3]), prior.resolve("originals/mods/gangscosmetics-2.0.3.jar"));
        Files.copy(Path.of(args[4]), prior.resolve("originals/mods/gangsmounts-1.0.4.jar"));
        StringBuilder marker = new StringBuilder("Seasonal files installed.\n");
        new TreeMap<>(ArmorVisibilityFixRestart.NEW).forEach((name, hash) ->
            marker.append("+ ").append(name).append(' ').append(hash).append('\n'));
        new TreeMap<>(ArmorVisibilityFixRestart.OLD).forEach((name, hash) ->
            marker.append("- ").append(name).append(' ').append(hash).append('\n'));
        Files.writeString(prior.resolve("started"), marker, StandardCharsets.US_ASCII);
        Files.writeString(prior.resolve("applied"), marker, StandardCharsets.US_ASCII);
        Files.copy(Path.of(args[5]), root.resolve("mods/gangscosmetics-2.0.4.jar"));
        Files.copy(Path.of(args[6]), root.resolve("mods/gangsmounts-1.0.5.jar"));
        try (var channel = FileChannel.open(root.resolve("world/session.lock"), StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            fail(() -> ArmorPersistenceRestart.update(root, false));
        }
        Path duplicate = root.resolve("mods/duplicate.jar");
        Files.copy(Path.of(args[5]), duplicate);
        fail(() -> ArmorPersistenceRestart.update(root, true));
        Files.delete(duplicate);
        Path old = root.resolve("mods/gangsmounts-1.0.5.jar");
        byte[] oldBytes = Files.readAllBytes(old);
        Files.writeString(old, "conflict");
        fail(() -> ArmorPersistenceRestart.update(root, false));
        if (Files.exists(root.resolve(ArmorPersistenceRestart.JOURNAL))) {
            throw new AssertionError("Preflight conflict created update journal");
        }
        Files.write(old, oldBytes);
        ArmorPersistenceRestart.update(root, true);
        ArmorPersistenceRestart.update(root, false);
        ArmorPersistenceRestart.update(root, false);
        for (var entry : ArmorPersistenceRestart.NEW.entrySet()) {
            HubSeasonFiles.check(root.resolve(entry.getKey()), entry.getValue());
        }
        for (var entry : ArmorPersistenceRestart.OLD.entrySet()) {
            if (Files.exists(root.resolve(entry.getKey()))) throw new AssertionError("Old mod remains active");
            HubSeasonFiles.check(root.resolve(ArmorPersistenceRestart.JOURNAL).resolve("originals")
                .resolve(entry.getKey()), entry.getValue());
        }
        HubSeasonFiles.check(root.resolve("mods").resolve(gold.newName()), gold.newHash());
        if (!Files.readString(visibility).equals("existing player choices")) throw new AssertionError("Player data changed");
        Path mounts = root.resolve("mods/gangsmounts-1.0.6.jar");
        checkMounts(Path.of(args[6]), mounts, root);
        Files.writeString(mounts, "later edit");
        fail(() -> ArmorPersistenceRestart.update(root, false));
        if (!Files.readString(mounts).equals("later edit")) throw new AssertionError("Later edit overwritten");
        System.out.println("PASS: prior journals, lock, duplicate/conflict detection, exact backups, replay, player data and version pin.");
    }

    private static void checkMounts(Path original, Path updated, Path root) throws Exception {
        try (JarFile before = new JarFile(original.toFile()); JarFile after = new JarFile(updated.toFile())) {
            if (before.size() != after.size()) throw new AssertionError("Unexpected Mounts jar entries");
            var entries = before.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                var replacement = after.getJarEntry(entry.getName());
                if (replacement == null) throw new AssertionError("Missing Mounts entry: " + entry.getName());
                if (entry.isDirectory() || entry.getName().equals("fabric.mod.json")) continue;
                try (var a = before.getInputStream(entry); var b = after.getInputStream(replacement)) {
                    if (!Arrays.equals(a.readAllBytes(), b.readAllBytes())) throw new AssertionError("Changed Mounts code or assets");
                }
            }
            var versions = new net.fabricmc.loader.impl.metadata.VersionOverrides();
            var overrides = new net.fabricmc.loader.impl.metadata.DependencyOverrides(root.resolve("config"));
            try (var metadata = after.getInputStream(after.getJarEntry("fabric.mod.json"))) {
                var parsed = net.fabricmc.loader.impl.metadata.ModMetadataParser.parseMetadata(
                    metadata, updated.toString(), java.util.List.of(), versions, overrides, false);
                var dependency = parsed.getDependencies().stream()
                    .filter(value -> value.getModId().equals("gangscosmetics")).findFirst().orElseThrow();
                for (String version : java.util.List.of("2.0.2", "2.0.3", "2.0.4", "2.0.5")) {
                    if (!dependency.matches(net.fabricmc.loader.api.Version.parse(version))) {
                        throw new AssertionError("Mounts rejects Cosmetics " + version);
                    }
                }
                if (dependency.matches(net.fabricmc.loader.api.Version.parse("2.1.0"))) {
                    throw new AssertionError("Mounts accepts untested Cosmetics 2.1.0");
                }
            }
        }
    }

    private static void fail(Action action) throws Exception {
        try {
            action.run();
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Expected rejection");
    }

    interface Action { void run() throws Exception; }
}
