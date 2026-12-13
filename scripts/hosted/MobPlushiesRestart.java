import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class MobPlushiesRestart {
    static final String PREDECESSOR = "gangs-armor-persistence-restart-1.0.0.jar";
    static final String PREDECESSOR_HASH = "4d1295a20d266774ba8c02b45cb7329112d4bca0b32651250b1fbfa8fca2820f";
    static final String NEW_MOD = "mods/gangsplushies-1.0.14-mob-rarity-preview.jar";
    static final String NEW_HASH = "308f7bc5534278217ab0606e2b511971df352e0d953b5d1ab3ae61693ec17901";
    static final String RULES_HASH = "328640f9a7dff1d2202366003b5afa16768909b2bb1363f29c06c934447d5e2f";
    static final Path JOURNAL = Path.of("backups", "mob-plushies-1.0.14");
    static final Map<String, String> OLD = Map.of(DisplayCaseFixRestart.MOD.toString().replace('\\', '/'), DisplayCaseFixRestart.NEW_HASH);
    static final Map<String, String> NEW = Map.of(NEW_MOD, NEW_HASH);

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve(PREDECESSOR), PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorPersistenceRestart.PREDECESSOR), ArmorPersistenceRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorVisibilityFixRestart.PREDECESSOR), ArmorVisibilityFixRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(ArmorMountsCompatRestart.PREDECESSOR), ArmorMountsCompatRestart.PREDECESSOR_HASH);
        ArmorClaimsRestart.verifyChain(root);
        ArmorPersistenceRestart.update(root, true);
        if (Files.exists(root.resolve(JOURNAL).resolve("mod").resolve("started"), LinkOption.NOFOLLOW_LINKS)) {
            installCompatiblePending(root);
        } else {
            ArmorClaimsRestart.installPending(root);
        }
        ArmorPersistenceRestart.update(root, false);
        install(root, payload("gangsplushies.jar"), payload("rules.json"));
        ChristmasHubRestart.startFabric(root, args);
    }

    static void installCompatiblePending(Path root) throws Exception {
        verifyReplacedInstallers(root);
        PlushieShopConfigRestart.install(root);
        EventLootRestart.install(root, EventLootRestart.payload());
        NeonSeventeenRestart.install(root);
        DisplayCaseRestart.install(root, DisplayCaseRestart.payload());
        HubCollisionRestart.install(root);
    }

    static void verifyReplacedInstallers(Path root) throws Exception {
        Path event = root.resolve(ArmorClaimsRestart.JOURNAL).resolve("event-plushie-rules");
        if (!EventLootRestart.sha256(HubAtomicFileUpdate.verifiedOriginal(event)).equals(ArmorClaimsRestart.EVENT_RULES_OLD_HASH)) {
            throw new IllegalStateException("Invalid previous plushie rules journal");
        }
        HubSeasonFiles.check(event.resolve("updated"), ArmorClaimsRestart.EVENT_RULES_HASH);
        Path fix = root.resolve(DisplayCaseFixRestart.JOURNAL);
        if (!EventLootRestart.sha256(HubAtomicFileUpdate.verifiedOriginal(fix)).equals(DisplayCaseFixRestart.OLD_HASH)) {
            throw new IllegalStateException("Invalid previous plushie mod journal");
        }
        HubSeasonFiles.check(fix.resolve("updated"), DisplayCaseFixRestart.NEW_HASH);
    }

    static void install(Path root, byte[] mod, byte[] rules) throws Exception {
        root = root.toAbsolutePath().normalize();
        if (!EventLootRestart.sha256(mod).equals(NEW_HASH) || !EventLootRestart.sha256(rules).equals(RULES_HASH)) {
            throw new IllegalStateException("Corrupt mob plushie payload");
        }
        Path world = root.resolve("world");
        HubSeasonFiles.checkParents(root, world);
        Path lock = world.resolve("session.lock");
        if (!Files.isRegularFile(lock, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Missing world lock");
        Path temporary = Files.createTempDirectory("mob-plushies-payload-");
        Path mods = temporary.resolve("mods");
        Path source = temporary.resolve(NEW_MOD);
        try {
            Files.createDirectory(mods);
            Files.write(source, mod);
            try (var channel = FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
                    var held = channel.tryLock()) {
                if (held == null) throw new IllegalStateException("World is still running");
                rejectDuplicates(root);
                preflightRules(root);
                Path journal = root.resolve(JOURNAL);
                HubSeasonFiles.preflight(root, temporary, journal.resolve("mod"), NEW, OLD);
                HubSeasonFiles.install(root, temporary, journal.resolve("mod"), NEW, OLD);
                HubAtomicFileUpdate.update(root.resolve(ArmorClaimsRestart.EVENT_RULES), journal.resolve("rules"), original -> {
                    if (!EventLootRestart.sha256(original).equals(ArmorClaimsRestart.EVENT_RULES_HASH)) {
                        throw new IllegalStateException("Unexpected original plushie rules");
                    }
                    return rules.clone();
                });
                HubSeasonFiles.check(root.resolve(ArmorClaimsRestart.EVENT_RULES), RULES_HASH);
            }
        } finally {
            Files.deleteIfExists(source);
            Files.deleteIfExists(mods);
            Files.deleteIfExists(temporary);
        }
    }

    private static void preflightRules(Path root) throws Exception {
        Path target = root.resolve(ArmorClaimsRestart.EVENT_RULES);
        Path journal = root.resolve(JOURNAL).resolve("rules");
        HubSeasonFiles.checkParents(root, target.getParent());
        HubSeasonFiles.checkParents(root, journal);
        Path original = journal.resolve("original");
        if (Files.exists(original, LinkOption.NOFOLLOW_LINKS)) {
            HubSeasonFiles.check(original, ArmorClaimsRestart.EVENT_RULES_HASH);
            if (Files.exists(journal.resolve("updated"), LinkOption.NOFOLLOW_LINKS)) {
                HubSeasonFiles.check(journal.resolve("updated"), RULES_HASH);
            }
            if (Files.exists(journal.resolve("applied"), LinkOption.NOFOLLOW_LINKS)) {
                HubAtomicFileUpdate.verifiedOriginal(journal);
                HubSeasonFiles.check(target, RULES_HASH);
                return;
            }
            String current = EventLootRestart.sha256(Files.readAllBytes(target));
            if (!current.equals(ArmorClaimsRestart.EVENT_RULES_HASH) && !current.equals(RULES_HASH)) {
                throw new IllegalStateException("Plushie rules changed during installation");
            }
        } else {
            HubSeasonFiles.check(target, ArmorClaimsRestart.EVENT_RULES_HASH);
        }
    }

    private static void rejectDuplicates(Path root) throws Exception {
        Path mods = root.resolve("mods");
        HubSeasonFiles.checkParents(root, mods);
        Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"gangsplushies\"");
        try (var files = Files.list(mods)) {
            for (Path file : files.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")).toList()) {
                String name = "mods/" + file.getFileName();
                if (OLD.containsKey(name) || NEW.containsKey(name)) continue;
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Invalid mod: " + file);
                try (JarFile jar = new JarFile(file.toFile())) {
                    var metadata = jar.getJarEntry("fabric.mod.json");
                    if (metadata == null) continue;
                    try (InputStream input = jar.getInputStream(metadata)) {
                        byte[] bytes = input.readNBytes(1048577);
                        if (bytes.length > 1048576) throw new IllegalStateException("Oversized metadata: " + file);
                        if (id.matcher(new String(bytes, java.nio.charset.StandardCharsets.UTF_8)).find()) {
                            throw new IllegalStateException("Competing plushie mod: " + file);
                        }
                    }
                }
            }
        }
    }

    private static byte[] payload(String name) throws Exception {
        try (InputStream input = MobPlushiesRestart.class.getResourceAsStream("/mob-plushies-1.0.14-payload/" + name)) {
            if (input == null) throw new IllegalStateException("Missing payload: " + name);
            return input.readAllBytes();
        }
    }
}
