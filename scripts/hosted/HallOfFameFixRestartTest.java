import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class HallOfFameFixRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        Path old = root.resolve(HallOfFameFixRestart.OLD);
        Path target = root.resolve(HallOfFameFixRestart.NEW);
        Files.createDirectories(old.getParent());
        Files.createDirectories(root.resolve("world"));
        Path lock = Files.createFile(root.resolve("world/session.lock"));
        Files.copy(Path.of(args[2]), old);
        Path config = root.resolve(HallOfFameFixRestart.ARTIFACTS);
        Path mimic = root.resolve(HallOfFameFixRestart.MIMIC);
        Files.createDirectories(config.getParent());
        Files.createDirectories(mimic.getParent());
        String liveConfig = "{\n  \"campsite\": {\n    \"mimicChance\": 0.25,\n    \"unrelated\": true\n  }\n}\n";
        Files.writeString(config, liveConfig);
        Files.copy(Path.of(args[4]), mimic);
        reject(root, "missing 1.0.92 journal");

        var journal = root.resolve(HallOfFameFixRestart.OLD_JOURNAL);
        var backup = journal.resolve("originals/mods/goldclaim-1.0.91.jar");
        Files.createDirectories(backup.getParent());
        Files.copy(Path.of(args[1]), backup);
        String identity = "Seasonal files installed.\n+ " + HallOfFameFixRestart.OLD + " " + HallOfFameFixRestart.OLD_HASH
            + "\n- mods/goldclaim-1.0.91.jar " + HallOfFameFixRestart.sha256(Files.readAllBytes(backup)) + "\n";
        Files.writeString(journal.resolve("started"), identity);
        reject(root, "1.0.92 journal not applied");
        Files.writeString(journal.resolve("applied"), identity);

        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE); var held = channel.lock()) {
            reject(root, "locked world");
        }
        var duplicate = old.resolveSibling("renamed.jar");
        Files.copy(old, duplicate);
        reject(root, "duplicate mod");
        Files.delete(duplicate);
        Files.writeString(config, liveConfig.replace("0.25", "0.001"));
        reject(root, "mimicChance not rebalanced");
        Files.writeString(config, liveConfig);
        byte[] loot = Files.readAllBytes(mimic);
        Files.writeString(mimic, "unexpected");
        reject(root, "unexpected Mimic loot");
        if (Files.exists(target)) throw new AssertionError("Modified mods before preflight passed");
        Files.write(mimic, loot);

        HallOfFameFixRestart.install(root);
        if (Files.exists(old)) throw new AssertionError("GoldClaim 1.0.92 still installed");
        HubSeasonFiles.check(target, args[3]);
        HubSeasonFiles.check(root.resolve(HallOfFameFixRestart.JOURNAL).resolve("originals").resolve(HallOfFameFixRestart.OLD),
            HallOfFameFixRestart.OLD_HASH);
        if (!Files.readString(config).equals(liveConfig)) throw new AssertionError("Artifacts config changed");
        HallOfFameFixRestart.install(root);
        Files.writeString(target, "unexpected");
        reject(root, "modified target");
        System.out.println("PASS: 1.0.92 journal, world lock, duplicate, Mimic state, 1.0.93 install, backup and replay");
    }

    private static void reject(Path root, String scenario) throws Exception {
        try {
            HallOfFameFixRestart.install(root);
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Expected rejection: " + scenario);
    }
}
