import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class ArmorVisibilityFixRestart {
    static final String PREDECESSOR = "gangs-armor-mounts-compat-restart-1.0.0.jar";
    static final String PREDECESSOR_HASH = "03da44d54fea012d45e374de03de3ca28395edd5cda9638fdc5364a33dfb7d58";
    static final Path JOURNAL = Path.of("backups", "armor-visibility-fix-1.0.0");
    static final Map<String, String> OLD = Map.of(
        "mods/gangscosmetics-2.0.3.jar", "2c11659fed34131e428998cd641d8f9dbfdc8cfbde28c2346bde79cc942fc4af",
        "mods/gangsmounts-1.0.4.jar", "b573071100667854d255558d935580f7fbf768a94525c46625218404b36a76ea");
    static final Map<String, String> NEW = Map.of(
        "mods/gangscosmetics-2.0.4.jar", "3081689cb2976a4454c99986a0e1576e0a12c5df113db67f42c71816248b1673",
        "mods/gangsmounts-1.0.5.jar", "c7df26dca2cbb5761971cf9acc3dddd46bd7b009fc6972e09075ec687cb1d70e");

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve(PREDECESSOR), PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorMountsCompatRestart.PREDECESSOR), ArmorMountsCompatRestart.PREDECESSOR_HASH);
        ArmorClaimsRestart.verifyChain(root);
        preflight(root);
        // These predecessor steps do not reinstall either mod being replaced.
        ArmorClaimsRestart.installPending(root);
        install(root);
        ChristmasHubRestart.startFabric(root, args);
    }

    static void install(Path root) throws Exception {
        update(root, false);
    }

    static void preflight(Path root) throws Exception {
        update(root, true);
    }

    private static void update(Path root, boolean preflight) throws Exception {
        Path world = root.resolve("world");
        HubSeasonFiles.checkParents(root, world);
        Path lockFile = world.resolve("session.lock");
        if (!Files.isRegularFile(lockFile, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing or invalid world lock");
        }
        try (var channel = FileChannel.open(lockFile, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            verifyPrior(root, ArmorClaimsRestart.MODS.get(1));
            verifyPrior(root, ArmorMountsCompatRestart.MOD);
            ArmorClaimsRestart.checkMod(root, ArmorClaimsRestart.MODS.get(0));
            rejectDuplicateMods(root);
            Path payload = Files.createTempDirectory("armor-visibility-fix-");
            Path mods = payload.resolve("mods");
            try {
                Files.createDirectory(mods);
                for (String name : NEW.keySet()) {
                    Path destination = payload.resolve(name);
                    try (InputStream input = ArmorVisibilityFixRestart.class.getResourceAsStream(
                            "/armor-visibility-fix-1.0.0-payload/" + destination.getFileName())) {
                        if (input == null) throw new IllegalStateException("Missing payload: " + name);
                        Files.copy(input, destination);
                    }
                }
                if (preflight) HubSeasonFiles.preflight(root, payload, root.resolve(JOURNAL), NEW, OLD);
                else HubSeasonFiles.install(root, payload, root.resolve(JOURNAL), NEW, OLD);
            } finally {
                for (String name : NEW.keySet()) Files.deleteIfExists(payload.resolve(name));
                Files.deleteIfExists(mods);
                Files.deleteIfExists(payload);
            }
            if (!preflight) System.out.println("[ArmorVisibilityFixRestart] Cosmetics 2.0.4 and Mounts 1.0.5 verified.");
        }
    }

    private static void verifyPrior(Path root, ArmorClaimsRestart.Mod mod) throws Exception {
        Path prior = root.resolve(ArmorClaimsRestart.JOURNAL).resolve(mod.id());
        HubSeasonFiles.checkParents(root, prior);
        HubSeasonFiles.check(prior.resolve(mod.oldName()), mod.oldHash());
        HubSeasonFiles.check(prior.resolve("APPLIED.txt"),
            EventLootRestart.sha256(mod.marker().getBytes(StandardCharsets.US_ASCII)));
    }

    private static void rejectDuplicateMods(Path root) throws Exception {
        Path mods = root.resolve("mods");
        HubSeasonFiles.checkParents(root, mods);
        Pattern ids = Pattern.compile("\"id\"\\s*:\\s*\"(?:gangscosmetics|gangsmounts)\"");
        try (var files = Files.list(mods)) {
            for (Path file : files.filter(p -> p.getFileName().toString()
                    .toLowerCase(java.util.Locale.ROOT).endsWith(".jar")).toList()) {
                String name = "mods/" + file.getFileName();
                if (OLD.containsKey(name) || NEW.containsKey(name)) continue;
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalStateException("Invalid mod file: " + file);
                }
                try (JarFile jar = new JarFile(file.toFile())) {
                    var entry = jar.getJarEntry("fabric.mod.json");
                    if (entry == null) continue;
                    try (InputStream input = jar.getInputStream(entry)) {
                        byte[] metadata = input.readNBytes(1048577);
                        if (metadata.length > 1048576) throw new IllegalStateException("Oversized metadata: " + file);
                        if (ids.matcher(new String(metadata, StandardCharsets.UTF_8)).find()) {
                            throw new IllegalStateException("Competing mod: " + file);
                        }
                    }
                }
            }
        }
    }
}
