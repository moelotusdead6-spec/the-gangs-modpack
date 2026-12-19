import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

/**
 * Replaces GoldClaim 1.0.92, whose Mimic-loot @Redirect collided with gangsdragonloot and stopped Fabric booting,
 * with 1.0.93. Requires the 1.0.92 Hall of Fame install (and its Mimic rebalance) to be fully applied already.
 */
public final class HallOfFameFixRestart {
    static final String OLD = "mods/goldclaim-1.0.92.jar";
    static final String OLD_HASH = "a40209231628c2229857cb968897ee41f141dda928697eb04f52b47d65b6c94f";
    static final String NEW = "mods/goldclaim-1.0.93.jar";
    static final Path OLD_JOURNAL = Path.of("backups", "goldclaim-hall-of-fame-1.0.92");
    static final Path JOURNAL = Path.of("backups", "goldclaim-hall-of-fame-1.0.93");
    private static final String PRIOR = "mods/goldclaim-1.0.91.jar";
    private static final String PRIOR_HASH = "a3a8c3ec0d2ae6e74dfd6fb1ed8ce31993716d35e6d572121e500b8dd11931af";
    private static final String HELPER = "gangs-blood-moon-restart-1.0.81-r4.jar";
    private static final String HELPER_HASH = "fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76";
    private static final String RESOURCE = "/hall-of-fame-fix-1.0.93-payload/";
    private static final Pattern GOLDCLAIM = Pattern.compile("\"id\"\\s*:\\s*\"goldclaim\"");
    static final Path MIMIC = Path.of("config", "paxi", "datapacks", "gangs_fixes", "data", "artifacts", "loot_tables", "entities", "mimic.json");
    static final String MIMIC_HASH = "3a1775f73bdb8db8dd49b565142cfe2ab89f2541e2de6402c74651eb1b4d3b0e";
    static final Path ARTIFACTS = Path.of("config", "artifacts", "common.json5");
    private static final Pattern MIMIC_CHANCE = Pattern.compile("(?m)^\\h*\"?mimicChance\"?\\h*:\\h*([0-9.]+)(?=\\h*[,}])");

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
        Path payload = Files.createTempDirectory("hall-of-fame-fix-install-");
        try {
            Files.createDirectory(payload.resolve("mods"));
            Files.write(payload.resolve(NEW), resource("goldclaim-1.0.93.jar"));
            Path lock = root.resolve("world").resolve("session.lock");
            HubSeasonFiles.checkParents(root, lock.getParent());
            try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
                 var held = channel.tryLock()) {
                if (held == null) throw new IllegalStateException("World is still running");
                verifyHallOfFame(root);
                rejectDuplicates(root);
                checkRebalance(root);
                HubSeasonFiles.install(root, payload, root.resolve(JOURNAL), Map.of(NEW, hash), Map.of(OLD, OLD_HASH));
                checkRebalance(root);
            }
            System.out.println("[HallOfFameFixRestart] GoldClaim 1.0.93, Mimic loot and campsite mimicChance 0.25 verified.");
        } finally {
            Files.deleteIfExists(payload.resolve(NEW));
            Files.deleteIfExists(payload.resolve("mods"));
            Files.deleteIfExists(payload);
        }
    }

    static void verifyHallOfFame(Path root) throws Exception {
        String identity = "Seasonal files installed.\n+ " + OLD + " " + OLD_HASH + "\n- " + PRIOR + " " + PRIOR_HASH + "\n";
        String marker = sha256(identity.getBytes(StandardCharsets.US_ASCII));
        Path journal = root.resolve(OLD_JOURNAL);
        HubSeasonFiles.checkParents(root, journal.resolve("originals").resolve("mods"));
        HubSeasonFiles.check(journal.resolve("started"), marker);
        HubSeasonFiles.check(journal.resolve("applied"), marker);
        HubSeasonFiles.check(journal.resolve("originals").resolve(PRIOR), PRIOR_HASH);
    }

    private static void checkRebalance(Path root) throws Exception {
        HubSeasonFiles.checkParents(root, root.resolve(MIMIC).getParent());
        HubSeasonFiles.check(root.resolve(MIMIC), MIMIC_HASH);
        Path config = root.resolve(ARTIFACTS);
        HubSeasonFiles.checkParents(root, config.getParent());
        if (!Files.isRegularFile(config, LinkOption.NOFOLLOW_LINKS) || Files.size(config) > 1_048_576) {
            throw new IllegalStateException("Invalid live file: " + ARTIFACTS);
        }
        var matcher = MIMIC_CHANCE.matcher(Files.readString(config));
        if (!matcher.find() || !matcher.group(1).equals("0.25") || matcher.find()) {
            throw new IllegalStateException("Could not verify campsite mimicChance 0.25");
        }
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
        try (var input = HallOfFameFixRestart.class.getResourceAsStream(RESOURCE + name)) {
            if (input == null) throw new IllegalStateException("Missing Hall of Fame fix payload: " + name);
            return input.readAllBytes();
        }
    }

    static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
