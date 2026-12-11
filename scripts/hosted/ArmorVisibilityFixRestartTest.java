import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.jar.JarFile;

public final class ArmorVisibilityFixRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("world"));
        Files.createDirectories(root.resolve("mods"));
        Files.createFile(root.resolve("world/session.lock"));
        var gold = ArmorClaimsRestart.MODS.get(0);
        var cosmetics = ArmorClaimsRestart.MODS.get(1);
        var mounts = ArmorMountsCompatRestart.MOD;
        prior(root, gold, Path.of(args[1]));
        prior(root, cosmetics, Path.of(args[2]));
        prior(root, mounts, Path.of(args[3]));
        Files.copy(Path.of(args[4]), root.resolve("mods").resolve(gold.newName()));
        Files.copy(Path.of(args[5]), root.resolve("mods").resolve(cosmetics.newName()));
        Files.copy(Path.of(args[6]), root.resolve("mods").resolve(mounts.newName()));
        try (var channel = FileChannel.open(root.resolve("world/session.lock"), StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            fail(() -> ArmorVisibilityFixRestart.install(root));
        }
        Path duplicate = root.resolve("mods/duplicate.jar");
        Files.copy(Path.of(args[5]), duplicate);
        fail(() -> ArmorVisibilityFixRestart.preflight(root));
        Files.delete(duplicate);
        Path oldMounts = root.resolve("mods").resolve(mounts.newName());
        byte[] mountBytes = Files.readAllBytes(oldMounts);
        Files.writeString(oldMounts, "conflict");
        fail(() -> ArmorVisibilityFixRestart.install(root));
        if (Files.exists(root.resolve(ArmorVisibilityFixRestart.JOURNAL))) {
            throw new AssertionError("Preflight conflict created update journal");
        }
        Files.write(oldMounts, mountBytes);
        ArmorVisibilityFixRestart.preflight(root);
        ArmorVisibilityFixRestart.install(root);
        ArmorVisibilityFixRestart.install(root);
        for (var entry : ArmorVisibilityFixRestart.NEW.entrySet()) {
            HubSeasonFiles.check(root.resolve(entry.getKey()), entry.getValue());
        }
        for (var entry : ArmorVisibilityFixRestart.OLD.entrySet()) {
            if (Files.exists(root.resolve(entry.getKey()))) throw new AssertionError("Old mod remains active");
            HubSeasonFiles.check(root.resolve(ArmorVisibilityFixRestart.JOURNAL).resolve("originals")
                .resolve(entry.getKey()), entry.getValue());
        }
        HubSeasonFiles.check(root.resolve("mods").resolve(gold.newName()), gold.newHash());
        Path newMounts = root.resolve("mods/gangsmounts-1.0.5.jar");
        checkMounts(Path.of(args[6]), newMounts, root);
        Files.writeString(newMounts, "later edit");
        fail(() -> ArmorVisibilityFixRestart.install(root));
        if (!Files.readString(newMounts).equals("later edit")) throw new AssertionError("Later edit overwritten");
        System.out.println("PASS: prior journals, lock, conflicts, duplicate IDs, exact backups, replay, GoldClaim preservation and Fabric version pin.");
    }

    private static void prior(Path root, ArmorClaimsRestart.Mod mod, Path original) throws Exception {
        Path dir = root.resolve(ArmorClaimsRestart.JOURNAL).resolve(mod.id());
        Files.createDirectories(dir);
        Files.copy(original, dir.resolve(mod.oldName()));
        Files.writeString(dir.resolve("APPLIED.txt"), mod.marker(), StandardCharsets.US_ASCII);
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
                for (String version : java.util.List.of("2.0.2", "2.0.3", "2.0.4")) {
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
