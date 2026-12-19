import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class HallOfFameRestart {
    static final String OLD = "mods/goldclaim-1.0.91.jar";
    static final String OLD_HASH = "a3a8c3ec0d2ae6e74dfd6fb1ed8ce31993716d35e6d572121e500b8dd11931af";
    static final String NEW = "mods/goldclaim-1.0.92.jar";
    static final Path OLD_JOURNAL = Path.of("backups", "goldclaim-championship-1.0.91");
    static final Path JOURNAL = Path.of("backups", "goldclaim-hall-of-fame-1.0.92");
    private static final String HELPER = "gangs-blood-moon-restart-1.0.81-r4.jar";
    private static final String HELPER_HASH = "fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76";
    private static final String RESOURCE = "/hall-of-fame-1.0.92-payload/";
    private static final Pattern GOLDCLAIM = Pattern.compile("\"id\"\\s*:\\s*\"goldclaim\"");
    static final Path MIMIC = Path.of("config", "paxi", "datapacks", "gangs_fixes", "data", "artifacts", "loot_tables", "entities", "mimic.json");
    static final String MIMIC_OLD_HASH = "2934615da50c558581d4669e9b579f39aac18b0895f2494a6fb35779c2ee752f";
    static final String MIMIC_HASH = "3a1775f73bdb8db8dd49b565142cfe2ab89f2541e2de6402c74651eb1b4d3b0e";
    static final Path ARTIFACTS = Path.of("config", "artifacts", "common.json5");
    private static final Pattern MIMIC_CHANCE = Pattern.compile("(?m)^(\\h*\"?mimicChance\"?\\h*:\\h*)([0-9.]+)(?=\\h*[,}])");

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        Path helper = root.resolve(HELPER);
        if (!Files.isRegularFile(helper, LinkOption.NOFOLLOW_LINKS)
                || !sha256(Files.readAllBytes(helper)).equals(HELPER_HASH)) {
            throw new IllegalStateException("Missing or changed launcher dependency: " + HELPER);
        }
        install(root);
        ChristmasHubRestart.startFabric(root, args);
    }

    static void install(Path root) throws Exception {
        String hash = new String(resource("goldclaim.sha256"), StandardCharsets.US_ASCII).strip();
        if (!hash.matches("[0-9a-f]{64}")) throw new IllegalStateException("Invalid embedded GoldClaim checksum");
        byte[] mimic = resource("mimic.json");
        if (!sha256(mimic).equals(MIMIC_HASH)) throw new IllegalStateException("Invalid embedded Mimic loot checksum");
        Path payload = Files.createTempDirectory("hall-of-fame-install-");
        try {
            Files.createDirectory(payload.resolve("mods"));
            Files.write(payload.resolve(NEW), resource("goldclaim-1.0.92.jar"));
            Path lock = root.resolve("world").resolve("session.lock");
            HubSeasonFiles.checkParents(root, lock.getParent());
            try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
                 var held = channel.tryLock()) {
                if (held == null) throw new IllegalStateException("World is still running");
                verifyChampionship(root);
                rejectDuplicates(root);
                byte[] oldLoot = readLiveFile(root, MIMIC);
                String lootHash = sha256(oldLoot);
                if (!MIMIC_OLD_HASH.equals(lootHash) && !MIMIC_HASH.equals(lootHash)) {
                    throw new IllegalStateException("Unexpected deployed Mimic loot checksum");
                }
                byte[] oldConfig = readLiveFile(root, ARTIFACTS);
                String config = new String(oldConfig, StandardCharsets.UTF_8);
                String chance = mimicChance(config);
                if (!chance.equals("0.001") && !chance.equals("0.25")) {
                    throw new IllegalStateException("Unexpected deployed campsite mimicChance");
                }
                HubSeasonFiles.install(root, payload, root.resolve(JOURNAL), Map.of(NEW, hash), Map.of(OLD, OLD_HASH));
                if (MIMIC_OLD_HASH.equals(lootHash)) replace(root, MIMIC, oldLoot, mimic);
                if (chance.equals("0.001")) {
                    var setting = MIMIC_CHANCE.matcher(config);
                    if (!setting.find()) throw new IllegalStateException("Missing campsite mimicChance");
                    String updated = config.substring(0, setting.start(2)) + "0.25" + config.substring(setting.end(2));
                    replace(root, ARTIFACTS, oldConfig, updated.getBytes(StandardCharsets.UTF_8));
                }
                HubSeasonFiles.check(root.resolve(MIMIC), MIMIC_HASH);
                if (!mimicChance(Files.readString(root.resolve(ARTIFACTS))).equals("0.25")) {
                    throw new IllegalStateException("Could not verify campsite mimicChance 0.25");
                }
            }
            System.out.println("[HallOfFameRestart] GoldClaim 1.0.92, Mimic loot and campsite mimicChance 0.25 verified.");
        } finally {
            Files.deleteIfExists(payload.resolve(NEW));
            Files.deleteIfExists(payload.resolve("mods"));
            Files.deleteIfExists(payload);
        }
    }

    private static byte[] readLiveFile(Path root, Path file) throws Exception {
        Path target = root.resolve(file);
        HubSeasonFiles.checkParents(root, target.getParent());
        if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS) || Files.size(target) > 1_048_576) {
            throw new IllegalStateException("Invalid live file: " + file);
        }
        return Files.readAllBytes(target);
    }

    private static String mimicChance(String config) {
        var matcher = MIMIC_CHANCE.matcher(config);
        if (!matcher.find()) throw new IllegalStateException("Missing campsite mimicChance");
        String chance = matcher.group(2);
        if (matcher.find()) throw new IllegalStateException("Ambiguous campsite mimicChance");
        return chance;
    }

    private static void replace(Path root, Path file, byte[] original, byte[] bytes) throws Exception {
        Path target = root.resolve(file);
        Path backup = root.resolve(JOURNAL).resolve("rebalance-originals").resolve(file);
        HubSeasonFiles.checkParents(root, backup.getParent());
        Files.createDirectories(backup.getParent());
        if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) writeAtomic(backup, original);
        HubSeasonFiles.check(backup, sha256(original));
        writeAtomic(target, bytes);
    }

    private static void writeAtomic(Path target, byte[] bytes) throws Exception {
        Path stage = Files.createTempFile(target.getParent(), "hall-of-fame-", ".tmp");
        try {
            Files.write(stage, bytes);
            Files.move(stage, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(stage);
        }
    }

    static void verifyChampionship(Path root) throws Exception {
        String prior = "mods/goldclaim-1.0.90.jar";
        String priorHash = "9feb1925d1fdbd7e038b25f90c2173ea7db6d8eb83c0fb50dc947a2a43bea2c5";
        String identity = "Seasonal files installed.\n+ " + OLD + " " + OLD_HASH + "\n- " + prior + " " + priorHash + "\n";
        String marker = sha256(identity.getBytes(StandardCharsets.US_ASCII));
        Path journal = root.resolve(OLD_JOURNAL);
        HubSeasonFiles.checkParents(root, journal.resolve("originals").resolve("mods"));
        HubSeasonFiles.check(journal.resolve("started"), marker);
        HubSeasonFiles.check(journal.resolve("applied"), marker);
        HubSeasonFiles.check(journal.resolve("originals").resolve(prior), priorHash);
    }

    private static void rejectDuplicates(Path root) throws Exception {
        try (var files = Files.list(root.resolve("mods"))) {
            for (Path file : files.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")).toList()) {
                String name = "mods/" + file.getFileName();
                if (name.equals(OLD) || name.equals(NEW)) continue;
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Invalid mod: " + file);
                try (var jar = new JarFile(file.toFile())) {
                    var metadata = jar.getJarEntry("fabric.mod.json");
                    if (metadata == null) continue;
                    try (var input = jar.getInputStream(metadata)) {
                        byte[] data = input.readNBytes(1_048_577);
                        if (data.length > 1_048_576 || GOLDCLAIM.matcher(new String(data, StandardCharsets.UTF_8)).find()) {
                            throw new IllegalStateException("Competing or unreadable GoldClaim mod: " + file);
                        }
                    }
                }
            }
        }
    }

    private static byte[] resource(String name) throws Exception {
        try (var input = HallOfFameRestart.class.getResourceAsStream(RESOURCE + name)) {
            if (input == null) throw new IllegalStateException("Missing Hall of Fame payload: " + name);
            return input.readAllBytes();
        }
    }

    static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
