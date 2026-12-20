import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Successor to the Hall of Fame fix launcher. Installs the trimmed campsite chest and barrel loot overrides,
 * raises Artifacts' campsite count from 1 to 20 (mimicChance stays 0.25), then hands off to
 * HallOfFameFixRestart, which re-verifies GoldClaim 1.0.93 and the Mimic rebalance before starting Fabric.
 */
public final class CampsiteRestart {
    static final String PREDECESSOR = "gangs-hall-of-fame-fix-restart-1.0.93.jar";
    static final String PREDECESSOR_HASH = "33a38087b6f4cf5dd0424103bd8146b03c617dbd1fd23b0494b4356cdf6709f1";
    private static final String HELPER = "gangs-blood-moon-restart-1.0.81-r4.jar";
    private static final String HELPER_HASH = "fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76";
    static final String GOLDCLAIM = "mods/goldclaim-1.0.93.jar";
    static final String GOLDCLAIM_HASH = "424cc7f9646132a8eac319a70beec2c568b33ba392eb2c00e61931490e9b7c33";
    static final String REPLACED_GOLDCLAIM = "mods/goldclaim-1.0.92.jar";
    static final String REPLACED_GOLDCLAIM_HASH = "a40209231628c2229857cb968897ee41f141dda928697eb04f52b47d65b6c94f";
    static final Path FIX_JOURNAL = Path.of("backups", "goldclaim-hall-of-fame-1.0.93");
    static final Path JOURNAL = Path.of("backups", "campsite-loot-1");
    private static final Path LOOT = Path.of("config", "paxi", "datapacks", "gangs_fixes", "data", "artifacts", "loot_tables");
    static final Path MIMIC = LOOT.resolve(Path.of("entities", "mimic.json"));
    static final String MIMIC_HASH = "3a1775f73bdb8db8dd49b565142cfe2ab89f2541e2de6402c74651eb1b4d3b0e";
    static final Path CHEST = LOOT.resolve(Path.of("chests", "campsite_chest.json"));
    static final String CHEST_HASH = "c3804a33529a28f6778f0694ae98da11805aab38ce2664884c0f71eb7f7745ee";
    static final Path BARREL = LOOT.resolve(Path.of("chests", "campsite_barrel.json"));
    static final String BARREL_HASH = "c6e148a7d5323678ac3dd47e1b4462814bb9c39831f393ec8126f529ecc73e85";
    static final Path ARTIFACTS = Path.of("config", "artifacts", "common.json5");
    static final String OLD_COUNT = "1";
    static final String NEW_COUNT = "20";
    private static final String RESOURCE = "/campsite-loot-1-payload/";
    private static final Pattern CAMPSITE = Pattern.compile("\"?campsite\"?\\s*:\\s*\\{");
    private static final Pattern COUNT = Pattern.compile("(?m)^(\\h*\"?count\"?\\h*:\\h*)(-?[0-9]+)(?=\\h*[,}\\r\\n])");
    private static final Pattern MIMIC_CHANCE = Pattern.compile("(?m)^\\h*\"?mimicChance\"?\\h*:\\h*([0-9.]+)(?=\\h*[,}])");

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        requireJar(root, PREDECESSOR, PREDECESSOR_HASH);
        requireJar(root, HELPER, HELPER_HASH);
        install(root);
        System.out.println("[CampsiteRestart] Handing off to " + PREDECESSOR + ".");
        HallOfFameFixRestart.main(args);
    }

    static void install(Path root) throws Exception {
        root = root.toAbsolutePath().normalize();
        Map<Path, byte[]> loot = Map.of(CHEST, payload("campsite_chest.json", CHEST_HASH),
            BARREL, payload("campsite_barrel.json", BARREL_HASH));
        Path lock = root.resolve("world").resolve("session.lock");
        HubSeasonFiles.checkParents(root, lock.getParent());
        try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var held = channel.tryLock()) {
            if (held == null) throw new IllegalStateException("World is still running");
            verifyHallOfFameFix(root);
            HubSeasonFiles.check(root.resolve(MIMIC), MIMIC_HASH);
            byte[] original = readLive(root, ARTIFACTS);
            String config = new String(original, StandardCharsets.UTF_8);
            String count = campsiteCount(config);
            if (!count.equals(OLD_COUNT) && !count.equals(NEW_COUNT)) {
                throw new IllegalStateException("Unexpected deployed campsite count " + count);
            }
            checkMimicChance(config);
            for (var file : loot.entrySet()) {
                Path target = root.resolve(file.getKey());
                if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)
                        && !sha256(readLive(root, file.getKey())).equals(sha256(file.getValue()))) {
                    throw new IllegalStateException("Unexpected deployed campsite loot: " + file.getKey());
                }
            }

            for (var file : loot.entrySet()) {
                Path target = root.resolve(file.getKey());
                if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) continue;
                ensureDirectory(root, target.getParent());
                writeAtomic(target, file.getValue());
            }
            if (count.equals(OLD_COUNT)) {
                Path backup = root.resolve(JOURNAL).resolve("originals").resolve(ARTIFACTS);
                ensureDirectory(root, backup.getParent());
                if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) writeAtomic(backup, original);
                if (!campsiteCount(Files.readString(backup, StandardCharsets.UTF_8)).equals(OLD_COUNT)) {
                    throw new IllegalStateException("Invalid Artifacts config backup");
                }
                writeAtomic(root.resolve(ARTIFACTS), withCampsiteCount(config, NEW_COUNT).getBytes(StandardCharsets.UTF_8));
            }

            HubSeasonFiles.check(root.resolve(CHEST), CHEST_HASH);
            HubSeasonFiles.check(root.resolve(BARREL), BARREL_HASH);
            HubSeasonFiles.check(root.resolve(MIMIC), MIMIC_HASH);
            String live = new String(readLive(root, ARTIFACTS), StandardCharsets.UTF_8);
            if (!campsiteCount(live).equals(NEW_COUNT)) throw new IllegalStateException("Could not verify campsite count 20");
            checkMimicChance(live);
        }
        System.out.println("[CampsiteRestart] Campsite loot overrides, campsite count 20 and mimicChance 0.25 verified.");
    }

    static void verifyHallOfFameFix(Path root) throws Exception {
        String identity = "Seasonal files installed.\n+ " + GOLDCLAIM + " " + GOLDCLAIM_HASH
            + "\n- " + REPLACED_GOLDCLAIM + " " + REPLACED_GOLDCLAIM_HASH + "\n";
        String marker = sha256(identity.getBytes(StandardCharsets.US_ASCII));
        Path journal = root.resolve(FIX_JOURNAL);
        HubSeasonFiles.checkParents(root, journal.resolve("originals").resolve("mods"));
        HubSeasonFiles.check(journal.resolve("started"), marker);
        HubSeasonFiles.check(journal.resolve("applied"), marker);
        HubSeasonFiles.check(journal.resolve("originals").resolve(REPLACED_GOLDCLAIM), REPLACED_GOLDCLAIM_HASH);
        HubSeasonFiles.check(root.resolve(GOLDCLAIM), GOLDCLAIM_HASH);
        if (Files.exists(root.resolve(REPLACED_GOLDCLAIM), LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("GoldClaim 1.0.92 returned");
        }
    }

    // Only the campsite block is searched so an unrelated "count" elsewhere can never be edited.
    private static int[] campsiteBlock(String config) {
        var start = CAMPSITE.matcher(config);
        if (!start.find()) throw new IllegalStateException("Missing Artifacts campsite settings");
        int begin = start.end();
        int end = config.indexOf('}', begin);
        if (end < 0 || start.find()) throw new IllegalStateException("Ambiguous Artifacts campsite settings");
        return new int[]{begin, end};
    }

    static String campsiteCount(String config) {
        int[] block = campsiteBlock(config);
        var matcher = COUNT.matcher(config).region(block[0], block[1]);
        if (!matcher.find()) throw new IllegalStateException("Missing campsite count");
        String value = matcher.group(2);
        if (matcher.find()) throw new IllegalStateException("Ambiguous campsite count");
        return value;
    }

    static String withCampsiteCount(String config, String value) {
        int[] block = campsiteBlock(config);
        var matcher = COUNT.matcher(config).region(block[0], block[1]);
        if (!matcher.find()) throw new IllegalStateException("Missing campsite count");
        return config.substring(0, matcher.start(2)) + value + config.substring(matcher.end(2));
    }

    private static void checkMimicChance(String config) {
        var matcher = MIMIC_CHANCE.matcher(config);
        if (!matcher.find() || !matcher.group(1).equals("0.25") || matcher.find()) {
            throw new IllegalStateException("Could not verify campsite mimicChance 0.25");
        }
    }

    private static byte[] readLive(Path root, Path file) throws Exception {
        Path target = root.resolve(file);
        HubSeasonFiles.checkParents(root, target.getParent());
        if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS) || Files.size(target) > 1_048_576) {
            throw new IllegalStateException("Invalid live file: " + file);
        }
        return Files.readAllBytes(target);
    }

    private static void ensureDirectory(Path root, Path directory) throws Exception {
        HubSeasonFiles.checkParents(root, directory);
        Files.createDirectories(directory);
        HubSeasonFiles.checkParents(root, directory);
    }

    private static void writeAtomic(Path target, byte[] bytes) throws Exception {
        Path stage = Files.createTempFile(target.getParent(), "campsite-", ".tmp");
        try {
            Files.write(stage, bytes);
            Files.move(stage, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(stage);
        }
    }

    private static void requireJar(Path root, String name, String hash) throws Exception {
        Path jar = root.resolve(name);
        if (!Files.isRegularFile(jar, LinkOption.NOFOLLOW_LINKS) || !sha256(Files.readAllBytes(jar)).equals(hash)) {
            throw new IllegalStateException("Missing or changed launcher dependency: " + name);
        }
    }

    private static byte[] payload(String name, String hash) throws Exception {
        try (var input = CampsiteRestart.class.getResourceAsStream(RESOURCE + name)) {
            if (input == null) throw new IllegalStateException("Missing campsite payload: " + name);
            byte[] bytes = input.readAllBytes();
            if (!sha256(bytes).equals(hash)) throw new IllegalStateException("Corrupt campsite payload: " + name);
            return bytes;
        }
    }

    static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
