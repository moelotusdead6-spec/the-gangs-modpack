import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.jar.JarFile;

public final class ArmorMountsCompatRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("world"));
        Files.createDirectories(root.resolve("mods"));
        Files.createFile(root.resolve(Path.of("world", "session.lock")));
        var mod = ArmorMountsCompatRestart.MOD;
        Path old = root.resolve("mods").resolve(mod.oldName());
        Files.copy(Path.of(args[1]), old);
        for (int index = 0; index < ArmorClaimsRestart.MODS.size(); index++) {
            Files.copy(Path.of(args[index + 2]), root.resolve("mods").resolve(ArmorClaimsRestart.MODS.get(index).newName()));
        }
        byte[] bytes = ArmorMountsCompatRestart.payload();
        try (var channel = FileChannel.open(root.resolve(Path.of("world", "session.lock")), StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            fail(() -> ArmorMountsCompatRestart.install(root, bytes));
        }
        fail(() -> ArmorMountsCompatRestart.install(root, new byte[0]));
        Path duplicate = root.resolve("mods").resolve("renamed-mounts.jar");
        Files.copy(old, duplicate);
        fail(() -> ArmorMountsCompatRestart.install(root, bytes));
        Files.delete(duplicate);
        ArmorMountsCompatRestart.install(root, bytes);
        ArmorMountsCompatRestart.install(root, bytes);
        Path target = root.resolve("mods").resolve(mod.newName());
        if (Files.exists(old)) throw new AssertionError("Old Mounts remains active");
        HubSeasonFiles.check(target, mod.newHash());
        HubSeasonFiles.check(root.resolve(ArmorClaimsRestart.JOURNAL).resolve(mod.id()).resolve(mod.oldName()), mod.oldHash());
        for (var installed : ArmorClaimsRestart.MODS) {
            HubSeasonFiles.check(root.resolve("mods").resolve(installed.newName()), installed.newHash());
        }
        try (JarFile original = new JarFile(Path.of(args[1]).toFile()); JarFile updated = new JarFile(target.toFile())) {
            var entries = original.entries();
            int count = 0;
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                count++;
                var replacement = updated.getJarEntry(entry.getName());
                if (replacement == null) throw new AssertionError("Missing jar entry: " + entry.getName());
                if (entry.isDirectory() || entry.getName().equals("fabric.mod.json")) continue;
                try (var before = original.getInputStream(entry); var after = updated.getInputStream(replacement)) {
                    if (!Arrays.equals(before.readAllBytes(), after.readAllBytes())) {
                        throw new AssertionError("Unexpected code/asset change: " + entry.getName());
                    }
                }
            }
            if (count != updated.size()) throw new AssertionError("Unexpected extra jar entries");
            var versions = new net.fabricmc.loader.impl.metadata.VersionOverrides();
            var overrides = new net.fabricmc.loader.impl.metadata.DependencyOverrides(root.resolve("config"));
            try (var metadata = updated.getInputStream(updated.getJarEntry("fabric.mod.json"))) {
                var parsed = net.fabricmc.loader.impl.metadata.ModMetadataParser.parseMetadata(
                    metadata, target.toString(), java.util.List.of(), versions, overrides, false);
                var dependency = parsed.getDependencies().stream()
                    .filter(value -> value.getKind() == net.fabricmc.loader.api.metadata.ModDependency.Kind.DEPENDS
                        && value.getModId().equals("gangscosmetics")).findFirst().orElseThrow();
                if (!dependency.matches(net.fabricmc.loader.api.Version.parse("2.0.2"))
                    || !dependency.matches(net.fabricmc.loader.api.Version.parse("2.0.3"))
                    || dependency.matches(net.fabricmc.loader.api.Version.parse("2.1.0"))
                    || dependency.matches(net.fabricmc.loader.api.Version.parse("2.0.1"))) {
                    throw new AssertionError("Mounts Cosmetics compatibility is incorrect");
                }
            }
            try (var metadata = original.getInputStream(original.getJarEntry("fabric.mod.json"))) {
                var parsed = net.fabricmc.loader.impl.metadata.ModMetadataParser.parseMetadata(
                    metadata, old.toString(), java.util.List.of(), versions, overrides, false);
                var dependency = parsed.getDependencies().stream()
                    .filter(value -> value.getModId().equals("gangscosmetics")).findFirst().orElseThrow();
                if (dependency.matches(net.fabricmc.loader.api.Version.parse("2.0.3"))) {
                    throw new AssertionError("Original Mounts did not reproduce the boot dependency failure");
                }
            }
        }
        Files.writeString(target, "later edit");
        fail(() -> ArmorMountsCompatRestart.install(root, bytes));
        if (!Files.readString(target).equals("later edit")) throw new AssertionError("Later edit overwritten");
        System.out.println("PASS: real Fabric dependency rejection/fix, metadata-only Mounts update, world lock, payload, duplicate IDs, exact backup, replay, later conflicts and preserved upgraded mods.");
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
