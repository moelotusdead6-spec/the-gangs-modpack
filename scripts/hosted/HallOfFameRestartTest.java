import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class HallOfFameRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        Path old = root.resolve(HallOfFameRestart.OLD);
        Path target = root.resolve(HallOfFameRestart.NEW);
        Files.createDirectories(old.getParent());
        Files.createDirectories(root.resolve("world"));
        Path lock = Files.createFile(root.resolve("world/session.lock"));
        Files.copy(Path.of(args[2]), old);
        reject(root, "missing journal");
        var journal = root.resolve(HallOfFameRestart.OLD_JOURNAL);
        var backup = journal.resolve("originals/mods/goldclaim-1.0.90.jar");
        Files.createDirectories(backup.getParent());
        Files.copy(Path.of(args[1]), backup);
        String identity = "Seasonal files installed.\n+ " + HallOfFameRestart.OLD + " " + HallOfFameRestart.OLD_HASH
            + "\n- mods/goldclaim-1.0.90.jar " + HallOfFameRestart.sha256(Files.readAllBytes(backup)) + "\n";
        Files.writeString(journal.resolve("started"), identity);
        Files.writeString(journal.resolve("applied"), identity);

        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE); var held = channel.lock()) {
            reject(root, "locked world");
        }
        var duplicate = old.resolveSibling("renamed.jar");
        Files.copy(old, duplicate);
        reject(root, "duplicate mod");
        Files.delete(duplicate);
        Path config = root.resolve(HallOfFameRestart.ARTIFACTS);
        Path mimic = root.resolve(HallOfFameRestart.MIMIC);
        Files.createDirectories(config.getParent());
        Files.createDirectories(mimic.getParent());
        String originalConfig = "{\n  \"archaeologyChance\": 0.0,\n  \"campsite\": {\n    \"mimicChance\": 0.001,\n    \"unrelated\": true\n  }\n}\n";
        String originalLoot = Files.readString(Path.of(args[4])).replace("\"chance\": 0.005", "\"chance\": 0.002");
        Files.writeString(config, originalConfig);
        Files.writeString(mimic, "unexpected");
        reject(root, "unknown deployed Mimic loot hash");
        if (Files.exists(target)) throw new AssertionError("Modified mods before Mimic preflight");
        Files.writeString(mimic, originalLoot);
        Files.writeString(config, originalConfig.replace("0.001", "0.1"));
        reject(root, "unknown deployed mimicChance");
        Files.writeString(config, originalConfig);
        HallOfFameRestart.install(root);
        if (!Files.readString(config).equals(originalConfig.replace("0.001", "0.25"))) throw new AssertionError("Other Artifacts config changed");
        HubSeasonFiles.check(mimic, HallOfFameRestart.MIMIC_HASH);
        HubSeasonFiles.check(root.resolve(HallOfFameRestart.JOURNAL).resolve("rebalance-originals").resolve(HallOfFameRestart.MIMIC),
            HallOfFameRestart.MIMIC_OLD_HASH);
        if (Files.exists(old)) throw new AssertionError("Old GoldClaim still installed");
        HubSeasonFiles.check(target, args[3]);
        HubSeasonFiles.check(root.resolve(HallOfFameRestart.JOURNAL).resolve("originals").resolve(HallOfFameRestart.OLD),
            HallOfFameRestart.OLD_HASH);
        HallOfFameRestart.install(root);
        Files.writeString(target, "unexpected");
        reject(root, "modified target");
        System.out.println("PASS: prior journal, world lock, duplicate, bad Mimic state, combined install, backups and replay");
    }

    private static void reject(Path root, String scenario) throws Exception {
        try {
            HallOfFameRestart.install(root);
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Expected rejection: " + scenario);
    }
}
