import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Set;

public final class NeonSeventeenRestart {
    static final String OLD_HASH = "0c9fcc4a8d8468b477f11214efdf8220bfd3e3402b7d56478caeda84efc26f29";
    static final String NEW_HASH = "eb805fc2e5f399f12c0a0c61f5b7c30628dd591e5416c008692b5c964373c7f4";
    static final String OLD_GUI_HASH = "4a172b39340c3b6a7db61f91bda866f4d4ba0424d77e7305cf1d37f08c96c897";
    static final String NEW_GUI_HASH = "0244c750a85396b3648ec25f6496d1b9693895a92e89bf0986a64b1a23f56261";
    static final String PREDECESSOR_HASH = "459c325fc50c1f22d922ff6a9d5fd8c6f803aea3fc624cf3b0031b0554419cd8";
    static final Path PAYLOAD = Path.of("neon-17-update", "neon-wall-wonders-gwbzt3mk.jar");
    static final Path MOD = Path.of("mods", "neon-wall-wonders-gwbzt3mk.jar");
    static final Path GUI_PAYLOAD = Path.of("shop-12-update", "gang-shop-ozsoihjx.jar");
    static final Path GUI = Path.of("mods", "gang-shop-ozsoihjx.jar");
    static final Path OVERRIDES = Path.of("config", "gangshop", "overrides.json");
    static final Path JOURNAL = Path.of("backups", "neon-17-update");
    static final List<String> DENY = List.of(
        "neon-wall-wonders-gwbzt3mk:neon_cat_black",
        "neon-wall-wonders-gwbzt3mk:neon_cat_calico",
        "neon-wall-wonders-gwbzt3mk:neon_cat_calico_tortoiseshell",
        "neon-wall-wonders-gwbzt3mk:neon_cat_gray_tabby",
        "neon-wall-wonders-gwbzt3mk:neon_cat_maine_coon",
        "neon-wall-wonders-gwbzt3mk:neon_cat_paw_art",
        "neon-wall-wonders-gwbzt3mk:neon_cat_russian_blue",
        "neon-wall-wonders-gwbzt3mk:neon_cat_siamese",
        "neon-wall-wonders-gwbzt3mk:neon_cat_tabby",
        "neon-wall-wonders-gwbzt3mk:neon_cat_tuxedo",
        "neon-wall-wonders-gwbzt3mk:neon_cat_white"
    );

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        HubSeasonFiles.check(root.resolve("gangs-display-case-fix-restart-1.0.1.jar"), PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseFixRestart.PREDECESSOR), DisplayCaseFixRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseRestart.PREDECESSOR), DisplayCaseRestart.PREDECESSOR_HASH);
        HubSeasonFiles.check(root.resolve(HubBorderSyncRestart.COLLISION), HubBorderSyncRestart.COLLISION_HASH);
        HubSeasonFiles.check(root.resolve(HubCollisionRestart.NEON_LAUNCHER), HubCollisionRestart.NEON_HASH);
        HubSeasonFiles.check(root.resolve(NeonRotationRestart.RECOVERY_LAUNCHER), NeonRotationRestart.RECOVERY_HASH);
        HubSeasonFiles.check(root.resolve("fabric-server-launch.jar"),
            "6f921315fe2f570c331ca877d1e815c29b93fdc4ad04ce0f0f5cdf4300710028");
        HubSeasonFiles.check(root.resolve("mods").resolve(HubBorderSyncRestart.NEW), HubBorderSyncRestart.NEW_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseFixRestart.MOD), DisplayCaseFixRestart.NEW_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseRestart.RECIPE), DisplayCaseRestart.RECIPE_HASH);
        if (!GangHubWeatherRestart.isPatched(root)) throw new IllegalStateException("Expected recovered hub weather");
        HubBorderSyncRestart.verifyPredecessor(root);
        install(root);
        DisplayCaseFixRestart.main(args);
    }

    static void install(Path root) throws Exception {
        root = root.toAbsolutePath().normalize();
        for (Path path : List.of(PAYLOAD.getParent(), GUI_PAYLOAD.getParent(), MOD.getParent(),
                OVERRIDES.getParent(), JOURNAL, Path.of("world"))) {
            HubSeasonFiles.checkParents(root, root.resolve(path));
        }
        HubSeasonFiles.check(root.resolve(PAYLOAD), NEW_HASH);
        HubSeasonFiles.check(root.resolve(GUI_PAYLOAD), NEW_GUI_HASH);
        Path lockFile = root.resolve(Path.of("world", "session.lock"));
        if (!Files.isRegularFile(lockFile, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Missing world lock");
        try (var channel = FileChannel.open(lockFile, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            try (var files = Files.list(root.resolve("mods"))) {
                for (Path file : files.toList()) {
                    if (file.equals(root.resolve(MOD)) || file.equals(root.resolve(GUI))
                            || !file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) continue;
                    try (var jar = new java.util.jar.JarFile(file.toFile())) {
                        var entry = jar.getJarEntry("fabric.mod.json");
                        if (entry == null) continue;
                        try (var input = jar.getInputStream(entry)) {
                            String metadata = new String(input.readNBytes(1048577), StandardCharsets.UTF_8);
                            if (metadata.length() > 1048576) throw new IllegalStateException("Oversized mod metadata: " + file);
                            if (java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"(?:neon-wall-wonders-gwbzt3mk|gang-shop-ozsoihjx)\"")
                                    .matcher(metadata).find()) {
                                throw new IllegalStateException("Unexpected competing mod: " + file);
                            }
                        }
                    }
                }
            }
            byte[] payload = Files.readAllBytes(root.resolve(PAYLOAD));
            if (!sha256(payload).equals(NEW_HASH)) throw new IllegalStateException("Corrupt Neon payload");
            byte[] guiPayload = Files.readAllBytes(root.resolve(GUI_PAYLOAD));
            if (!sha256(guiPayload).equals(NEW_GUI_HASH)) throw new IllegalStateException("Corrupt shop GUI payload");
            Path modJournal = root.resolve(JOURNAL).resolve("mod");
            Path guiJournal = root.resolve(JOURNAL).resolve("shop-gui");
            Path overridesJournal = root.resolve(JOURNAL).resolve("overrides");
            boolean modApplied = Files.exists(modJournal.resolve("applied"), LinkOption.NOFOLLOW_LINKS);
            if (!modApplied && !Files.exists(modJournal.resolve("original"), LinkOption.NOFOLLOW_LINKS)) {
                HubSeasonFiles.check(root.resolve(MOD), OLD_HASH);
            }
            if (!Files.exists(guiJournal.resolve("applied"), LinkOption.NOFOLLOW_LINKS)
                    && !Files.exists(guiJournal.resolve("original"), LinkOption.NOFOLLOW_LINKS)) {
                HubSeasonFiles.check(root.resolve(GUI), OLD_GUI_HASH);
            }
            boolean overridesApplied = Files.exists(overridesJournal.resolve("applied"), LinkOption.NOFOLLOW_LINKS);
            if (!overridesApplied && !Files.exists(overridesJournal.resolve("original"), LinkOption.NOFOLLOW_LINKS)) {
                mergeOverrides(ClaimTrustRestart.decode(Files.readAllBytes(root.resolve(OVERRIDES))));
            }
            HubAtomicFileUpdate.update(root.resolve(OVERRIDES), overridesJournal, original ->
                mergeOverrides(ClaimTrustRestart.decode(original)).getBytes(StandardCharsets.UTF_8));
            HubAtomicFileUpdate.update(root.resolve(MOD), modJournal, original -> {
                if (!sha256(original).equals(OLD_HASH)) throw new IllegalStateException("Unexpected original Neon jar");
                return payload.clone();
            });
            HubAtomicFileUpdate.update(root.resolve(GUI), guiJournal, original -> {
                if (!sha256(original).equals(OLD_GUI_HASH)) throw new IllegalStateException("Unexpected original shop GUI");
                return guiPayload.clone();
            });
            HubSeasonFiles.check(root.resolve(MOD), NEW_HASH);
            HubSeasonFiles.check(root.resolve(GUI), NEW_GUI_HASH);
            if (!sha256(HubAtomicFileUpdate.verifiedOriginal(modJournal)).equals(OLD_HASH)) {
                throw new IllegalStateException("Unexpected Neon backup");
            }
            if (!sha256(HubAtomicFileUpdate.verifiedOriginal(guiJournal)).equals(OLD_GUI_HASH)) {
                throw new IllegalStateException("Unexpected shop GUI backup");
            }
            System.out.println("[NeonSeventeenRestart] Neon 17 and shop GUI 12 installed; shop exclusions preserved.");
        }
    }

    static String mergeOverrides(String json) {
        int open = ClaimTrustRestart.findTopLevelValue(json, "denyItems", '{');
        Set<String> existing = ClaimTrustRestart.objectKeys(json, open);
        for (String id : DENY) {
            if (existing.contains(id)) throw new IllegalStateException("New Neon already configured in shop: " + id);
        }
        return ClaimTrustRestart.addDenyEntries(json, DENY);
    }

    static String sha256(byte[] bytes) throws Exception {
        return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
