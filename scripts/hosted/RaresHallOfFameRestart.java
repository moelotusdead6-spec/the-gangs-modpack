import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class RaresHallOfFameRestart {
    static final String NEW = "mods/goldclaim-1.0.94.jar";
    static final Path JOURNAL = Path.of("backups", "goldclaim-rares-hall-of-fame-1.0.94");
    private static final String PAYLOAD = "/rares-hof-1.0.94-payload/";
    private static final Map<String, String> DEPENDENCIES = Map.of(
        "gangs-campsite-restart-1.jar", "96f459e64eb30b5bc5cbdf1345efe67825178aa19eb0384ffb90a372fff8ac0a",
        CampsiteRestart.PREDECESSOR, CampsiteRestart.PREDECESSOR_HASH,
        "gangs-blood-moon-restart-1.0.81-r4.jar", "fd55007026e30a28def8211010ffd364fbbbaee8ccf1f4181dfaa260e6beec76");
    private static final Pattern MIMIC_CHANCE = Pattern.compile("(?m)^\\h*\"?mimicChance\"?\\h*:\\h*([0-9.]+)(?=\\h*[,}])");
    private static final Pattern MOD_ID = Pattern.compile("\"id\"\\s*:\\s*\"goldclaim\"");

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        for (var dependency : DEPENDENCIES.entrySet()) {
            HubSeasonFiles.check(root.resolve(dependency.getKey()), dependency.getValue());
        }
        install(root);
        ChristmasHubRestart.startFabric(root, args);
    }

    static void install(Path root) throws Exception {
        root = root.toAbsolutePath().normalize();
        Path journal = root.resolve(JOURNAL);
        Path payload = Files.createTempDirectory("rares-hof-1.0.94-");
        try {
            String hash = new String(resource("goldclaim.sha256"), StandardCharsets.US_ASCII).strip();
            if (!hash.matches("[0-9a-f]{64}")) throw new IllegalStateException("Invalid GoldClaim checksum");
            Files.createDirectory(payload.resolve("mods"));
            Files.write(payload.resolve(NEW), resource("goldclaim-1.0.94.jar"));
            HubSeasonFiles.check(payload.resolve(NEW), hash);
            HubSeasonFiles.checkParents(root, journal);
            if (Files.notExists(journal.resolve("started"), LinkOption.NOFOLLOW_LINKS)) {
                // The predecessor must run its compatible install, but its main still requires the old GoldClaim jar.
                CampsiteRestart.install(root);
            }
            Path lock = root.resolve("world/session.lock");
            HubSeasonFiles.checkParents(root, lock.getParent());
            try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
                 var held = channel.tryLock()) {
                if (held == null) throw new IllegalStateException("World is still running");
                checkCampsites(root);
                rejectDuplicates(root);
                HubSeasonFiles.install(root, payload, journal, Map.of(NEW, hash),
                    Map.of(CampsiteRestart.GOLDCLAIM, CampsiteRestart.GOLDCLAIM_HASH));
            }
            System.out.println("[RaresHallOfFameRestart] GoldClaim 1.0.94 and campsite settings verified.");
        } finally {
            Files.deleteIfExists(payload.resolve(NEW));
            Files.deleteIfExists(payload.resolve("mods"));
            Files.deleteIfExists(payload);
        }
    }

    private static void checkCampsites(Path root) throws Exception {
        HubSeasonFiles.checkParents(root, root.resolve(CampsiteRestart.CHEST).getParent());
        HubSeasonFiles.checkParents(root, root.resolve(CampsiteRestart.MIMIC).getParent());
        HubSeasonFiles.check(root.resolve(CampsiteRestart.CHEST), CampsiteRestart.CHEST_HASH);
        HubSeasonFiles.check(root.resolve(CampsiteRestart.BARREL), CampsiteRestart.BARREL_HASH);
        HubSeasonFiles.check(root.resolve(CampsiteRestart.MIMIC), CampsiteRestart.MIMIC_HASH);
        Path config = root.resolve(CampsiteRestart.ARTIFACTS);
        HubSeasonFiles.checkParents(root, config.getParent());
        if (!Files.isRegularFile(config, LinkOption.NOFOLLOW_LINKS) || Files.size(config) > 1_048_576) {
            throw new IllegalStateException("Invalid Artifacts config");
        }
        String text = Files.readString(config);
        var chance = MIMIC_CHANCE.matcher(text);
        if (!"20".equals(CampsiteRestart.campsiteCount(text)) || !chance.find()
                || !"0.25".equals(chance.group(1)) || chance.find()) {
            throw new IllegalStateException("Campsite count or mimicChance changed");
        }
    }

    private static void rejectDuplicates(Path root) throws Exception {
        HubSeasonFiles.checkParents(root, root.resolve("mods"));
        try (var files = Files.list(root.resolve("mods"))) {
            for (Path file : files.filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".jar")).toList()) {
                String relative = "mods/" + file.getFileName();
                if (relative.equals(NEW) || relative.equals(CampsiteRestart.GOLDCLAIM)) continue;
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Invalid mod: " + file);
                try (var jar = new JarFile(file.toFile())) {
                    var metadata = jar.getJarEntry("fabric.mod.json");
                    if (metadata == null) continue;
                    try (var input = jar.getInputStream(metadata)) {
                        byte[] data = input.readNBytes(1_048_577);
                        if (data.length > 1_048_576 || MOD_ID.matcher(new String(data, StandardCharsets.UTF_8)).find()) {
                            throw new IllegalStateException("Competing or unreadable GoldClaim mod: " + file);
                        }
                    }
                }
            }
        }
    }

    private static byte[] resource(String name) throws Exception {
        try (var input = RaresHallOfFameRestart.class.getResourceAsStream(PAYLOAD + name)) {
            if (input == null) throw new IllegalStateException("Missing GoldClaim payload " + name);
            return input.readAllBytes();
        }
    }
}
