import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

public final class ArtifactsRestartTest {
    public static void main(String[] args) throws Exception {
        Path repo = Path.of(args[0]).toAbsolutePath().normalize();
        Path root = Path.of(args[1]).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("mods"));
        Files.createDirectories(root.resolve("world"));
        Files.createFile(root.resolve("world/session.lock"));
        Files.copy(repo.resolve("artifacts/artifacts-fabric-9.5.17.jar"), root.resolve(ArtifactsRestart.MOD));
        for (Path file : new Path[]{ArtifactsRestart.REWARD, ArtifactsRestart.RULES, ArtifactsRestart.MIMIC, ArtifactsRestart.CONFIG}) {
            Files.createDirectories(root.resolve(file).getParent());
            Files.copy(repo.resolve(file), root.resolve(file));
        }
        ArtifactsRestart.verify(root);

        Path config = root.resolve(ArtifactsRestart.CONFIG);
        String original = Files.readString(config);
        // Cloth Config rewrites the file with tabs and comments on load.
        Files.writeString(config, "{\n\t// The chance everlasting beef drops\n\t\"everlastingBeefChance\": 0.0,\n"
            + "\t\"entityEquipmentChance\": 0.0,\n\t\"archaeologyChance\": 0.0,\n\t\"modifyHurtSounds\": true,\n"
            + "\t/* To prevent artifacts from appearing as chest loot, set this to 10000. */\n\t\"artifactRarity\": 10000.0\n}");
        ArtifactsRestart.verify(root);
        for (String bad : new String[]{
                original.replace("10000.0", "1.0"),
                original.replace("\"archaeologyChance\": 0.0", "\"archaeologyChance\": 0.0625"),
                original.replace("\"everlastingBeefChance\": 0.0,", ""),
                original + "\n\"artifactRarity\": 1.0"}) {
            Files.writeString(config, bad);
            reject(() -> ArtifactsRestart.verify(root));
        }
        Files.writeString(config, original);

        for (Path pinned : new Path[]{ArtifactsRestart.REWARD, ArtifactsRestart.RULES, ArtifactsRestart.MIMIC}) {
            byte[] bytes = Files.readAllBytes(root.resolve(pinned));
            Files.writeString(root.resolve(pinned), "{}");
            reject(() -> ArtifactsRestart.verify(root));
            Files.write(root.resolve(pinned), bytes);
        }
        Files.move(root.resolve(ArtifactsRestart.MIMIC), root.resolve("mimic.json"));
        reject(() -> ArtifactsRestart.verify(root));
        Files.move(root.resolve("mimic.json"), root.resolve(ArtifactsRestart.MIMIC));

        Path duplicate = root.resolve("mods/duplicate.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(duplicate))) {
            jar.putNextEntry(new JarEntry("fabric.mod.json"));
            jar.write("{\"id\": \"artifacts\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            jar.closeEntry();
        }
        reject(() -> ArtifactsRestart.verify(root));
        Files.delete(duplicate);

        try (var channel = FileChannel.open(root.resolve("world/session.lock"), StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            reject(() -> ArtifactsRestart.verify(root));
        }
        ArtifactsRestart.verify(root);

        // A completed predecessor journal is accepted after its target was legitimately replaced.
        Path target = root.resolve("journal-target.json");
        Path journal = root.resolve("backups/journal-test");
        Files.writeString(target, "old");
        String oldHash = EventLootRestart.sha256("old".getBytes());
        String newHash = EventLootRestart.sha256("new".getBytes());
        reject(() -> ArtifactsRestart.verifyReplaced(journal, oldHash, newHash));
        HubAtomicFileUpdate.update(target, journal, bytes -> "new".getBytes());
        Files.writeString(target, "replaced later");
        ArtifactsRestart.verifyReplaced(journal, oldHash, newHash);
        reject(() -> ArtifactsRestart.verifyReplaced(journal, newHash, newHash));
        Files.writeString(journal.resolve("updated"), "tampered");
        reject(() -> ArtifactsRestart.verifyReplaced(journal, oldHash, newHash));
        System.out.println("PASS: pinned files, rewritten config, unsafe config, duplicate mod, lock and journals");
    }

    interface Action { void run() throws Exception; }

    static void reject(Action action) throws Exception {
        try { action.run(); } catch (Exception expected) { return; }
        throw new AssertionError("Expected failure");
    }
}
