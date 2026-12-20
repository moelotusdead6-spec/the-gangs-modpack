import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class RaresHallOfFameRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(root.resolve("mods"));
        Files.createDirectories(root.resolve("world"));
        Files.createFile(root.resolve("world/session.lock"));
        Path original = root.resolve(CampsiteRestart.GOLDCLAIM);
        Files.copy(Path.of(args[1]), original);
        Path journal = root.resolve(CampsiteRestart.FIX_JOURNAL);
        Path predecessorBackup = journal.resolve("originals").resolve(CampsiteRestart.REPLACED_GOLDCLAIM);
        Files.createDirectories(predecessorBackup.getParent());
        Files.copy(Path.of(args[2]), predecessorBackup);
        String marker = "Seasonal files installed.\n+ " + CampsiteRestart.GOLDCLAIM + " " + CampsiteRestart.GOLDCLAIM_HASH
            + "\n- " + CampsiteRestart.REPLACED_GOLDCLAIM + " " + CampsiteRestart.REPLACED_GOLDCLAIM_HASH + "\n";
        Files.writeString(journal.resolve("started"), marker);
        Files.writeString(journal.resolve("applied"), marker);
        Path config = root.resolve(CampsiteRestart.ARTIFACTS);
        Path mimic = root.resolve(CampsiteRestart.MIMIC);
        Files.createDirectories(config.getParent());
        Files.createDirectories(mimic.getParent());
        Files.writeString(config, "{\n  \"campsite\": {\n    \"count\": 1,\n    \"mimicChance\": 0.25,\n  }\n}\n");
        Files.copy(Path.of(args[3]), mimic);
        Path rotation = root.resolve("config/goldclaim/rotating-rares.json");
        Files.createDirectories(rotation.getParent());
        Files.writeString(rotation, "{\"neons\":[]}\n");

        try (var lock = FileChannel.open(root.resolve("world/session.lock"), StandardOpenOption.WRITE);
             var held = lock.lock()) {
            rejects(root);
        }
        if (!Files.exists(original) || Files.exists(root.resolve(RaresHallOfFameRestart.NEW))) {
            throw new AssertionError("Locked world was modified");
        }
        RaresHallOfFameRestart.install(root);
        HubSeasonFiles.check(root.resolve(RaresHallOfFameRestart.NEW), args[4]);
        HubSeasonFiles.check(root.resolve(RaresHallOfFameRestart.JOURNAL).resolve("originals").resolve(CampsiteRestart.GOLDCLAIM),
            CampsiteRestart.GOLDCLAIM_HASH);
        if (Files.exists(original) || !"20".equals(CampsiteRestart.campsiteCount(Files.readString(config)))) {
            throw new AssertionError("GoldClaim or pending campsite upgrade did not apply");
        }
        RaresHallOfFameRestart.install(root);
        if (!Files.readString(rotation).equals("{\"neons\":[]}\n")) throw new AssertionError("Existing rotation changed");
        Files.writeString(root.resolve(CampsiteRestart.CHEST), "{}");
        rejects(root);
        System.out.println("PASS: locked world refused, pending campsite installed, GoldClaim backed up and replaced, "
            + "replay preserved rotation, and changed loot refused.");
    }

    private static void rejects(Path root) throws Exception {
        try {
            RaresHallOfFameRestart.install(root);
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected install rejection");
    }
}
