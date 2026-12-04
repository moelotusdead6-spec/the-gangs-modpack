import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;

final class HubSeasonRestore {
    private static final String WEATHER = "mods/gangshubweather-1.0.0.jar";
    private static final String WEATHER_HASH = "23c228ee565e3b81905e9c0fe809e31d21a9029dbf216d0131833b145928d46c";
    private static final Path DEFINITION = Path.of("config", "paxi", "datapacks",
        "gangs_christmas_hub", "data", "gangs", "dimension", "hub.json");

    // The caller must hold the world lock and must not start the server after any failure.
    static void restore(Path root, byte[] holidayDefinition, byte[] originalDefinition) throws Exception {
        root = root.toAbsolutePath().normalize();
        Path backup = root.resolve(Path.of("backups", "christmas-hub"));
        Path restore = backup.resolve("restore");
        Path definition = root.resolve(DEFINITION);
        Path definitionJournal = restore.resolve("definition");
        Path filesJournal = restore.resolve("files");
        Path payload = backup.resolve(Path.of("payload", "files"));
        HubSeasonFiles.checkParents(root, definition.getParent());
        HubSeasonFiles.checkParents(root, restore);
        HubDirectorySwap.verifiedBackupHash(backup.resolve("original-hub"),
            backup.resolve(Path.of("install", "hub-swap")));
        HubAtomicFileUpdate.verifiedOriginal(backup.resolve(Path.of("install", "waystones")));
        HubAtomicFileUpdate.verifiedOriginal(backup.resolve(Path.of("install", "furniture")));
        HubAtomicFileUpdate.verifiedOriginal(backup.resolve(Path.of("install", "config")));
        HubSeasonFiles.preflight(root, payload, filesJournal, Map.of(), Map.of(WEATHER, WEATHER_HASH));
        if (!Files.isRegularFile(definition, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing holiday dimension definition");
        }
        if (!Files.exists(definitionJournal, LinkOption.NOFOLLOW_LINKS)
                && !Arrays.equals(Files.readAllBytes(definition), holidayDefinition)) {
            throw new IllegalStateException("Holiday dimension definition changed");
        }
        HubSeasonWorld.restore(root);
        HubAtomicFileUpdate.update(definition, definitionJournal, current -> {
            if (!Arrays.equals(current, holidayDefinition)) {
                throw new IllegalStateException("Holiday dimension definition changed");
            }
            return originalDefinition.clone();
        });
        if (!Arrays.equals(Files.readAllBytes(definition), originalDefinition)) {
            throw new IllegalStateException("Restored dimension definition changed");
        }
        HubSeasonFiles.install(root, payload, filesJournal, Map.of(), Map.of(WEATHER, WEATHER_HASH));
    }
}
