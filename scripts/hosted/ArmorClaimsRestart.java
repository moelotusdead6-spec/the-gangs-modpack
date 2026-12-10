import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class ArmorClaimsRestart {
    static final Path JOURNAL = Path.of("backups", "armor-claims-1.0.1");
    static final Path EVENT_RULES = Path.of("config", "gangsplushies", "rules.json");
    static final String EVENT_RULES_OLD_HASH = "b064ae9cbb5aa41d5a2b85125924c4c7e40e6d10933888e03ef3e2ab49822eed";
    static final String EVENT_RULES_HASH = "237842755cf85eb088ebaaff050558ceea6f4e081135688f351154064864f0d1";
    static final String EVENT_LAUNCHER = "gangs-event-loot-restart-1.0.0.jar";
    static final String EVENT_HASH = "e526d443d760632066d8939688d90f9fd8c596faae15109474444f6e95165b99";
    static final List<Mod> MODS = List.of(
        new Mod("goldclaim", "goldclaim-1.0.85.jar", "goldclaim-1.0.87.jar",
            "242387bfa4cc4c87daf1456aa968da93472f9613c6b04dcb86a77be79c8b91c0",
            "ea97a78f0b0aa63b6d56d0f83cbd37a517b6b83b77cb9c20364e740c1fafd5be"),
        new Mod("gangscosmetics", "gangscosmetics-2.0.2.jar", "gangscosmetics-2.0.3.jar",
            "ed6bc5ca0bbe88e85d62300600df8486bb8b92c5e8f1a6bc368faaaed5b3bfc1",
            "2c11659fed34131e428998cd641d8f9dbfdc8cfbde28c2346bde79cc942fc4af")
    );

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        verifyChain(root);
        preflight(root);
        installPending(root);
        installMods(root);
        // Older main methods require or reinstall GoldClaim 1.0.85. Preserve their compatible
        // install steps above, then start Fabric directly rather than replaying those launchers.
        ChristmasHubRestart.startFabric(root, args);
    }

    static void verifyChain(Path root) throws Exception {
        HubSeasonFiles.check(root.resolve(EVENT_LAUNCHER), EVENT_HASH);
        HubSeasonFiles.check(root.resolve(EventLootRestart.PREDECESSOR), EventLootRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(PlushieShopConfigRestart.PREDECESSOR), PlushieShopConfigRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve("gangs-display-case-fix-restart-1.0.1.jar"), NeonSeventeenRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseFixRestart.PREDECESSOR), DisplayCaseFixRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseRestart.PREDECESSOR), DisplayCaseRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(HubBorderSyncRestart.COLLISION), HubBorderSyncRestart.COLLISION_HASH);
        HubSeasonFiles.check(root.resolve(HubCollisionRestart.NEON_LAUNCHER), HubCollisionRestart.NEON_HASH);
        HubSeasonFiles.check(root.resolve(NeonRotationRestart.RECOVERY_LAUNCHER), NeonRotationRestart.RECOVERY_HASH);
        HubSeasonFiles.check(root.resolve("fabric-server-launch.jar"),
            "6f921315fe2f570c331ca877d1e815c29b93fdc4ad04ce0f0f5cdf4300710028");
        HubBorderSyncRestart.verifyPredecessor(root);
        Path border = root.resolve(HubBorderSyncRestart.BACKUP);
        HubSeasonFiles.check(border.resolve(HubBorderSyncRestart.OLD), HubBorderSyncRestart.OLD_HASH);
        HubSeasonFiles.check(border.resolve("APPLIED.txt"),
            EventLootRestart.sha256(HubBorderSyncRestart.APPLIED.getBytes(StandardCharsets.US_ASCII)));
        if (!GangHubWeatherRestart.isPatched(root)) {
            throw new IllegalStateException("Expected recovered Gangs Hub Weather 1.0.0");
        }
    }

    static void installPending(Path root) throws Exception {
        PlushieShopConfigRestart.install(root);
        installEventRules(root);
        EventLootRestart.install(root, EventLootRestart.payload());
        NeonSeventeenRestart.install(root);
        DisplayCaseFixRestart.install(root, DisplayCaseFixRestart.payload());
        DisplayCaseRestart.install(root, DisplayCaseRestart.payload());
        HubCollisionRestart.install(root);
    }

    static void installEventRules(Path root) throws Exception {
        byte[] bytes = payload("event-plushie-rules.json");
        if (!EventLootRestart.sha256(bytes).equals(EVENT_RULES_HASH)) {
            throw new IllegalStateException("Corrupt event plushie rules payload");
        }
        Path target = root.resolve(EVENT_RULES);
        Path journal = root.resolve(JOURNAL).resolve("event-plushie-rules");
        HubSeasonFiles.checkParents(root, target.getParent());
        HubSeasonFiles.checkParents(root, journal);
        try (var channel = worldChannel(root); var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            HubAtomicFileUpdate.update(target, journal, original -> {
                if (!EventLootRestart.sha256(original).equals(EVENT_RULES_OLD_HASH)) {
                    throw new IllegalStateException("Event plushie rules changed since staging");
                }
                return bytes.clone();
            });
            HubSeasonFiles.check(target, EVENT_RULES_HASH);
            if (!EventLootRestart.sha256(HubAtomicFileUpdate.verifiedOriginal(journal)).equals(EVENT_RULES_OLD_HASH)) {
                throw new IllegalStateException("Invalid event plushie rules backup");
            }
            System.out.println("[ArmorClaimsRestart] Event large-plushie pool installed and verified.");
        }
    }

    static void preflight(Path root) throws Exception {
        try (var channel = worldChannel(root); var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            for (Mod mod : MODS) {
                if (!EventLootRestart.sha256(payload(mod)).equals(mod.newHash())) {
                    throw new IllegalStateException("Corrupt payload: " + mod.newName());
                }
                checkMod(root, mod);
            }
        }
    }

    static void installMods(Path root) throws Exception {
        try (var channel = worldChannel(root); var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            for (Mod mod : MODS) checkMod(root, mod);
            for (Mod mod : MODS) {
                byte[] bytes = payload(mod);
                if (!EventLootRestart.sha256(bytes).equals(mod.newHash())) {
                    throw new IllegalStateException("Corrupt payload: " + mod.newName());
                }
                Path old = root.resolve("mods").resolve(mod.oldName());
                Path target = root.resolve("mods").resolve(mod.newName());
                Path journal = root.resolve(JOURNAL).resolve(mod.id());
                Path backup = journal.resolve(mod.oldName());
                Path marker = journal.resolve("APPLIED.txt");
                if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) continue;
                if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) write(backup, Files.readAllBytes(old), mod.oldHash());
                if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) write(target, bytes, mod.newHash());
                if (Files.exists(old, LinkOption.NOFOLLOW_LINKS)) Files.delete(old);
                byte[] completed = mod.marker().getBytes(StandardCharsets.US_ASCII);
                write(marker, completed, EventLootRestart.sha256(completed));
                checkMod(root, mod);
                System.out.println("[ArmorClaimsRestart] Installed " + mod.newName() + "; exact original backed up.");
            }
        }
    }

    private static FileChannel worldChannel(Path root) throws Exception {
        HubSeasonFiles.checkParents(root, root.resolve("world"));
        Path lock = root.resolve(Path.of("world", "session.lock"));
        if (!Files.isRegularFile(lock, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing or invalid world lock");
        }
        return FileChannel.open(lock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
    }

    static void checkMod(Path root, Mod mod) throws Exception {
        Path mods = root.resolve("mods");
        Path journal = root.resolve(JOURNAL).resolve(mod.id());
        HubSeasonFiles.checkParents(root, mods);
        HubSeasonFiles.checkParents(root, journal);
        Path old = mods.resolve(mod.oldName());
        Path target = mods.resolve(mod.newName());
        Path backup = journal.resolve(mod.oldName());
        Path marker = journal.resolve("APPLIED.txt");
        boolean hasOld = Files.exists(old, LinkOption.NOFOLLOW_LINKS);
        boolean hasTarget = Files.exists(target, LinkOption.NOFOLLOW_LINKS);
        boolean hasBackup = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
        if (hasOld) HubSeasonFiles.check(old, mod.oldHash());
        if (hasTarget) HubSeasonFiles.check(target, mod.newHash());
        if (hasBackup) HubSeasonFiles.check(backup, mod.oldHash());
        if (!hasOld && !(hasTarget && hasBackup)) throw new IllegalStateException("Missing recoverable " + mod.id());
        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) {
            HubSeasonFiles.check(marker, EventLootRestart.sha256(mod.marker().getBytes(StandardCharsets.US_ASCII)));
            if (hasOld || !hasTarget || !hasBackup) throw new IllegalStateException("Invalid completed " + mod.id() + " update");
        }
        Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"" + Pattern.quote(mod.id()) + "\"");
        try (var files = Files.list(mods)) {
            for (Path file : files.filter(path -> path.getFileName().toString()
                    .toLowerCase(java.util.Locale.ROOT).endsWith(".jar")).toList()) {
                if (file.equals(old) || file.equals(target)) continue;
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalStateException("Invalid mod file: " + file);
                }
                try (JarFile jar = new JarFile(file.toFile())) {
                    var entry = jar.getJarEntry("fabric.mod.json");
                    if (entry == null) continue;
                    try (InputStream input = jar.getInputStream(entry)) {
                        byte[] metadata = input.readNBytes(1048577);
                        if (metadata.length > 1048576) throw new IllegalStateException("Oversized mod metadata: " + file);
                        if (id.matcher(new String(metadata, StandardCharsets.UTF_8)).find()) {
                            throw new IllegalStateException("Competing " + mod.id() + " mod: " + file);
                        }
                    }
                }
            }
        }
    }

    static byte[] payload(Mod mod) throws Exception {
        return payload(mod.newName());
    }

    private static byte[] payload(String name) throws Exception {
        try (InputStream input = ArmorClaimsRestart.class.getResourceAsStream(
                "/armor-claims-1.0.1-payload/" + name)) {
            if (input == null) throw new IllegalStateException("Missing payload: " + name);
            return input.readAllBytes();
        }
    }

    private static void write(Path target, byte[] bytes, String hash) throws Exception {
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "armor-claims-", ".tmp");
        try {
            Files.write(temp, bytes);
            HubSeasonFiles.check(temp, hash);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            HubSeasonFiles.check(target, hash);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    record Mod(String id, String oldName, String newName, String oldHash, String newHash) {
        String marker() {
            return id + " installed.\n" + oldHash + "\n" + newHash + "\n";
        }
    }
}
