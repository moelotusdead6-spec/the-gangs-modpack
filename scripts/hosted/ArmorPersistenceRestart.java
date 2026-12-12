import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class ArmorPersistenceRestart {
    static final String PREDECESSOR = "gangs-armor-visibility-fix-restart-1.0.0.jar";
    static final String PREDECESSOR_HASH = "35532f29b63857012326a0d8def084eb2ce054b9c35356e9f824792fc1050830";
    static final Path JOURNAL = Path.of("backups", "armor-persistence-1.0.0");
    static final Map<String, String> OLD = ArmorVisibilityFixRestart.NEW;
    static final Map<String, String> NEW = Map.of(
        "mods/gangscosmetics-2.0.5.jar", "da5f8d66e2f569f69f570736fbfd750d7eaca3c13b0e0ea8e487b98e57e29716",
        "mods/gangsmounts-1.0.6.jar", "38a2b6bc002439125e4cb0cf4c737e1dbd077b1904bf039020efcfb4d0a5f591");

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve(PREDECESSOR), PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorVisibilityFixRestart.PREDECESSOR), ArmorVisibilityFixRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorMountsCompatRestart.PREDECESSOR), ArmorMountsCompatRestart.PREDECESSOR_HASH);
        ArmorClaimsRestart.verifyChain(root);
        update(root, true);
        ArmorClaimsRestart.installPending(root);
        update(root, false);
        ChristmasHubRestart.startFabric(root, args);
    }

    static void update(Path root, boolean preflight) throws Exception {
        Path world = root.resolve("world");
        HubSeasonFiles.checkParents(root, world);
        Path lockFile = world.resolve("session.lock");
        if (!Files.isRegularFile(lockFile, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing or invalid world lock");
        }
        try (var channel = FileChannel.open(lockFile, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            verifyPrior(root);
            ArmorClaimsRestart.checkMod(root, ArmorClaimsRestart.MODS.get(0));
            rejectDuplicateMods(root);
            Path payload = Files.createTempDirectory("armor-persistence-");
            Path mods = payload.resolve("mods");
            try {
                Files.createDirectory(mods);
                for (String name : NEW.keySet()) {
                    Path destination = payload.resolve(name);
                    try (InputStream input = ArmorPersistenceRestart.class.getResourceAsStream(
                            "/armor-persistence-1.0.0-payload/" + destination.getFileName())) {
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
            if (!preflight) System.out.println("[ArmorPersistenceRestart] Saved armour login fix installed.");
        }
    }

    private static void verifyPrior(Path root) throws Exception {
        Path prior = root.resolve(ArmorVisibilityFixRestart.JOURNAL);
        HubSeasonFiles.checkParents(root, prior);
        StringBuilder marker = new StringBuilder("Seasonal files installed.\n");
        new TreeMap<>(ArmorVisibilityFixRestart.NEW).forEach((name, hash) ->
            marker.append("+ ").append(name).append(' ').append(hash).append('\n'));
        new TreeMap<>(ArmorVisibilityFixRestart.OLD).forEach((name, hash) ->
            marker.append("- ").append(name).append(' ').append(hash).append('\n'));
        String hash = EventLootRestart.sha256(marker.toString().getBytes(StandardCharsets.US_ASCII));
        HubSeasonFiles.check(prior.resolve("started"), hash);
        HubSeasonFiles.check(prior.resolve("applied"), hash);
        for (var entry : ArmorVisibilityFixRestart.OLD.entrySet()) {
            HubSeasonFiles.check(prior.resolve("originals").resolve(entry.getKey()), entry.getValue());
        }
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
