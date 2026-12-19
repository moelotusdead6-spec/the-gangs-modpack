import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Successor to the kits countdown launcher. The Artifacts files (mod jar, event reward, plushie rules,
 * Mimic loot override and Artifacts config) are uploaded directly while the server is stopped or idle.
 * The previous chain re-pins the old reward and plushie-rules hashes on every boot, so this launcher
 * replays the compatible steps, verifies those two completed installers through their journals instead,
 * pins the new files and then starts Fabric.
 */
public final class ArtifactsRestart {
    static final String PREDECESSOR = "gangs-kits-countdown-restart-1.0.90.jar";
    static final String PREDECESSOR_HASH = "1cd777cba0d56e798342997c18da133d4e778a62510dcf9ae3a5d2efe2bc0007";
    static final String MOD = "mods/artifacts-fabric-9.5.17.jar";
    static final String MOD_HASH = "7a2ce37ac5a0a762546df8c0f974d3466056457d85c7af22cbef669640a71d66";
    static final Path REWARD = Path.of("config", "paxi", "datapacks", "gangs_kits",
        "data", "gangs", "loot_tables", "events", "reward.json");
    static final String REWARD_HASH = "a41bf5c6cc377ad87be9206cead1c30df3da7c24c2aaffeb552c67535c9aa659";
    static final Path RULES = Path.of("config", "gangsplushies", "rules.json");
    static final String RULES_HASH = "b338166269c8ed9d4d0539a59df65972367fac978022ba5c8b7ba438d0871a06";
    static final Path MIMIC = Path.of("config", "paxi", "datapacks", "gangs_fixes",
        "data", "artifacts", "loot_tables", "entities", "mimic.json");
    static final String MIMIC_HASH = "2934615da50c558581d4669e9b579f39aac18b0895f2494a6fb35779c2ee752f";
    // Cloth Config rewrites this file on every load, so its values are validated instead of its bytes.
    static final Path CONFIG = Path.of("config", "artifacts", "common.json5");
    private static final String COUNTDOWN_PAYLOAD = "/kits-countdown-1.0.90-payload/goldclaim-1.0.90.jar";
    private static final String PLUSHIE_PAYLOAD = "/mob-plushies-1.0.15-payload/gangsplushies.jar";

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve(PREDECESSOR), PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(KitsCountdownRestart.PREDECESSOR), KitsCountdownRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(KitsRestart.PREDECESSOR), KitsRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(MobPlushiesRestart.PREDECESSOR), MobPlushiesRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorPersistenceRestart.PREDECESSOR), ArmorPersistenceRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorVisibilityFixRestart.PREDECESSOR), ArmorVisibilityFixRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorMountsCompatRestart.PREDECESSOR), ArmorMountsCompatRestart.PREDECESSOR_HASH);
        ArmorClaimsRestart.verifyChain(root);
        KitsCountdownRestart.verifyPredecessor(root);
        KitsRestart.verifyArmor(root);
        installCompatiblePending(root);
        verifyMobPlushies(root);
        KitsRestart.verifyNeon(root);
        KitsCountdownRestart.install(root, payload(COUNTDOWN_PAYLOAD));
        verify(root);
        ChristmasHubRestart.startFabric(root, args);
    }

    // MobPlushiesRestart.installCompatiblePending without re-pinning the replaced event reward.
    static void installCompatiblePending(Path root) throws Exception {
        MobPlushiesRestart.verifyReplacedInstallers(root);
        PlushieShopConfigRestart.install(root);
        verifyReplaced(root.resolve(EventLootRestart.JOURNAL), EventLootRestart.OLD_HASH, EventLootRestart.NEW_HASH);
        NeonSeventeenRestart.install(root);
        DisplayCaseRestart.install(root, DisplayCaseRestart.payload());
        HubCollisionRestart.install(root);
    }

    // MobPlushiesRestart.install, already applied, without re-pinning the replaced plushie rules.
    static void verifyMobPlushies(Path root) throws Exception {
        Path journal = root.resolve(MobPlushiesRestart.JOURNAL);
        String identity = identity(MobPlushiesRestart.NEW, MobPlushiesRestart.OLD);
        HubSeasonFiles.check(journal.resolve("mod").resolve("started"), identity);
        HubSeasonFiles.check(journal.resolve("mod").resolve("applied"), identity);
        HubSeasonFiles.check(root.resolve(MobPlushiesRestart.NEW_MOD), MobPlushiesRestart.NEW_HASH);
        if (!EventLootRestart.sha256(payload(PLUSHIE_PAYLOAD)).equals(MobPlushiesRestart.NEW_HASH)) {
            throw new IllegalStateException("Corrupt plushie payload");
        }
        for (var old : MobPlushiesRestart.OLD.entrySet()) {
            if (Files.exists(root.resolve(old.getKey()), LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Previous plushie mod returned");
            }
            HubSeasonFiles.check(journal.resolve("mod").resolve("originals").resolve(old.getKey()), old.getValue());
        }
        verifyReplaced(journal.resolve("rules"), ArmorClaimsRestart.EVENT_RULES_HASH, MobPlushiesRestart.RULES_HASH);
    }

    static void verifyReplaced(Path journal, String original, String updated) throws Exception {
        if (!EventLootRestart.sha256(HubAtomicFileUpdate.verifiedOriginal(journal)).equals(original)) {
            throw new IllegalStateException("Invalid completed update journal: " + journal);
        }
        HubSeasonFiles.check(journal.resolve("updated"), updated);
    }

    static void verify(Path root) throws Exception {
        root = root.toAbsolutePath().normalize();
        HubSeasonFiles.checkParents(root, root.resolve("world"));
        Path lock = root.resolve(Path.of("world", "session.lock"));
        if (!Files.isRegularFile(lock, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Missing world lock");
        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var held = channel.tryLock()) {
            if (held == null) throw new IllegalStateException("World is still running");
            HubSeasonFiles.check(root.resolve(MOD), MOD_HASH);
            rejectDuplicates(root);
            HubSeasonFiles.check(root.resolve(REWARD), REWARD_HASH);
            HubSeasonFiles.check(root.resolve(RULES), RULES_HASH);
            HubSeasonFiles.check(root.resolve(MIMIC), MIMIC_HASH);
            checkConfig(root.resolve(CONFIG));
            System.out.println("[ArtifactsRestart] Artifacts 9.5.17, event kit, Mimic loot and config verified.");
        }
    }

    static void checkConfig(Path file) throws Exception {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 65536) {
            throw new IllegalStateException("Missing or invalid Artifacts config: " + file);
        }
        String text = Files.readString(file, StandardCharsets.UTF_8);
        if (!(number(text, "artifactRarity") > 9999)) throw new IllegalStateException("Artifacts chest loot is enabled");
        for (String key : new String[]{"everlastingBeefChance", "entityEquipmentChance", "archaeologyChance"}) {
            if (number(text, key) != 0) throw new IllegalStateException("Artifacts " + key + " is not 0");
        }
    }

    private static double number(String text, String key) {
        Matcher matcher = Pattern.compile("\"" + key + "\"\\s*:\\s*([-+0-9.eE]+)").matcher(text);
        if (!matcher.find()) throw new IllegalStateException("Missing Artifacts setting " + key);
        double value = Double.parseDouble(matcher.group(1));
        if (matcher.find()) throw new IllegalStateException("Duplicate Artifacts setting " + key);
        return value;
    }

    private static void rejectDuplicates(Path root) throws Exception {
        Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"artifacts\"");
        try (var files = Files.list(root.resolve("mods"))) {
            for (Path file : files.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")).toList()) {
                if (file.equals(root.resolve(MOD))) continue;
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Invalid mod " + file);
                try (JarFile jar = new JarFile(file.toFile())) {
                    var metadata = jar.getJarEntry("fabric.mod.json");
                    if (metadata == null) continue;
                    try (var input = jar.getInputStream(metadata)) {
                        byte[] data = input.readNBytes(1048577);
                        if (data.length > 1048576 || id.matcher(new String(data, StandardCharsets.UTF_8)).find()) {
                            throw new IllegalStateException("Competing Artifacts mod " + file);
                        }
                    }
                }
            }
        }
    }

    private static String identity(Map<String, String> additions, Map<String, String> replaced) throws Exception {
        StringBuilder text = new StringBuilder("Seasonal files installed.\n");
        new TreeMap<>(additions).forEach((name, hash) -> text.append("+ ").append(name).append(' ').append(hash).append('\n'));
        new TreeMap<>(replaced).forEach((name, hash) -> text.append("- ").append(name).append(' ').append(hash).append('\n'));
        return EventLootRestart.sha256(text.toString().getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] payload(String name) throws Exception {
        try (InputStream input = ArtifactsRestart.class.getResourceAsStream(name)) {
            if (input == null) throw new IllegalStateException("Missing payload " + name);
            return input.readAllBytes();
        }
    }
}
