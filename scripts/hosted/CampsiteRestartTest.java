import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class CampsiteRestartTest {
    private static final String LIVE_CONFIG = "{\n\t// The chance everlasting beef drops\n\t\"everlastingBeefChance\": 0.0,\n"
        + "\t\"campsite\": {\n\t\t/* How many times a campsite will attempt to generate per chunk\n"
        + "\t\t   Set this to 0 to prevent campsites from generating\n\t\t*/\n\t\t\"count\": 1,\n"
        + "\t\t\"minY\": -60,\n\t\t\"maxY\": 40,\n\t\t\"mimicChance\": 0.25,\n\t\t\"useModdedChests\": false,\n"
        + "\t\t\"allowLightSources\": false\n\t},\n\t\"other\": {\n\t\t\"count\": 1\n\t},\n\t\"artifactRarity\": 10000.0\n}";

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        byte[] v91 = Files.readAllBytes(Path.of(args[1]));
        byte[] v92 = Files.readAllBytes(Path.of(args[2]));
        byte[] v93 = Files.readAllBytes(Path.of(args[3]));
        Files.createDirectories(root.resolve("world"));
        Path lock = Files.createFile(root.resolve("world/session.lock"));
        Path config = root.resolve(CampsiteRestart.ARTIFACTS);
        Path mimic = root.resolve(CampsiteRestart.MIMIC);
        Files.createDirectories(config.getParent());
        Files.createDirectories(mimic.getParent());
        Files.writeString(config, LIVE_CONFIG);
        Files.copy(Path.of(args[4]), mimic);
        Files.createDirectories(root.resolve("mods"));
        Files.write(root.resolve(CampsiteRestart.GOLDCLAIM), v93);
        journal(root, HallOfFameFixRestart.OLD_JOURNAL, HallOfFameFixRestart.OLD, v92, "mods/goldclaim-1.0.91.jar", v91, true);
        reject(root, "missing 1.0.93 journal", null);
        journal(root, CampsiteRestart.FIX_JOURNAL, CampsiteRestart.GOLDCLAIM, v93, CampsiteRestart.REPLACED_GOLDCLAIM, v92, false);
        reject(root, "1.0.93 journal not applied", null);
        journal(root, CampsiteRestart.FIX_JOURNAL, CampsiteRestart.GOLDCLAIM, v93, CampsiteRestart.REPLACED_GOLDCLAIM, v92, true);

        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE); var held = channel.lock()) {
            reject(root, "locked world", null);
        }
        Files.write(root.resolve(CampsiteRestart.REPLACED_GOLDCLAIM), v92);
        reject(root, "GoldClaim 1.0.92 returned", "GoldClaim 1.0.92 returned");
        Files.delete(root.resolve(CampsiteRestart.REPLACED_GOLDCLAIM));
        Files.writeString(config, LIVE_CONFIG.replace("\"count\": 1,", "\"count\": 5,"));
        reject(root, "unexpected campsite count", "Unexpected deployed campsite count 5");
        Files.writeString(config, LIVE_CONFIG.replace("0.25", "0.001"));
        reject(root, "mimicChance changed", "mimicChance 0.25");
        Files.writeString(config, LIVE_CONFIG);
        byte[] loot = Files.readAllBytes(mimic);
        Files.writeString(mimic, "unexpected");
        reject(root, "unexpected Mimic loot", null);
        Files.write(mimic, loot);
        Path chest = root.resolve(CampsiteRestart.CHEST);
        Files.createDirectories(chest.getParent());
        Files.writeString(chest, "{}");
        reject(root, "unexpected campsite loot", "Unexpected deployed campsite loot");
        Files.delete(chest);
        if (!Files.readString(config).equals(LIVE_CONFIG)) throw new AssertionError("Config changed before preflight passed");
        if (Files.exists(root.resolve(CampsiteRestart.BARREL))) throw new AssertionError("Loot written before preflight passed");

        CampsiteRestart.install(root);
        String expected = LIVE_CONFIG.replace("\t\t\"count\": 1,", "\t\t\"count\": 20,");
        if (!Files.readString(config).equals(expected)) throw new AssertionError("Config edit was not limited to campsite.count");
        HubSeasonFiles.check(chest, CampsiteRestart.CHEST_HASH);
        HubSeasonFiles.check(root.resolve(CampsiteRestart.BARREL), CampsiteRestart.BARREL_HASH);
        HubSeasonFiles.check(mimic, CampsiteRestart.MIMIC_HASH);
        Path backup = root.resolve(CampsiteRestart.JOURNAL).resolve("originals").resolve(CampsiteRestart.ARTIFACTS);
        if (!Files.readString(backup).equals(LIVE_CONFIG)) throw new AssertionError("Original config not backed up");

        // Replay, as on every later boot, then let the predecessor re-verify the shared state.
        CampsiteRestart.install(root);
        HallOfFameFixRestart.install(root);
        HubSeasonFiles.check(root.resolve(CampsiteRestart.GOLDCLAIM), CampsiteRestart.GOLDCLAIM_HASH);
        if (!Files.readString(config).equals(expected)) throw new AssertionError("Replay changed the config");

        // Cloth Config rewrites the file on boot; the launcher must keep accepting the rewritten count.
        Files.writeString(config, expected.replace("\t", "  "));
        CampsiteRestart.install(root);
        Files.writeString(chest, "tampered");
        reject(root, "tampered campsite loot", "Unexpected deployed campsite loot");
        System.out.println("PASS: journals, world lock, GoldClaim, config and loot preflight, install, backup, replay and hand-off checks");
    }

    private static void journal(Path root, Path dir, String added, byte[] addedBytes, String replaced, byte[] replacedBytes,
                                boolean applied) throws Exception {
        Path journal = root.resolve(dir);
        Path backup = journal.resolve("originals").resolve(replaced);
        Files.createDirectories(backup.getParent());
        Files.write(backup, replacedBytes);
        String identity = "Seasonal files installed.\n+ " + added + " " + CampsiteRestart.sha256(addedBytes)
            + "\n- " + replaced + " " + CampsiteRestart.sha256(replacedBytes) + "\n";
        Files.writeString(journal.resolve("started"), identity);
        if (applied) Files.writeString(journal.resolve("applied"), identity);
    }

    private static void reject(Path root, String scenario, String message) throws Exception {
        try {
            CampsiteRestart.install(root);
        } catch (Exception expected) {
            if (message == null || String.valueOf(expected.getMessage()).contains(message)) return;
            throw new AssertionError("Wrong rejection for " + scenario + ": " + expected, expected);
        }
        throw new AssertionError("Expected rejection: " + scenario);
    }
}
