import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;

public final class HubSeasonWorldTest {
    private static final String HUB = "gangs:hub";
    private static final String RSW = "multiworld:rsw";
    private static final String MODEL = "b".repeat(64);
    private static final Map<String, Integer> MAPPINGS = Map.of(MODEL, 121);
    private static final String CONFIG = "{\n  \"portalHubDimension\": \"gangs:hub\",\n"
        + "  \"hubTeleportX\": 0,\n  \"hubTeleportY\": 68,\n  \"hubTeleportZ\": 0,\n"
        + "  \"hubTeleportYaw\": 0,\n  \"hubTeleportPitch\": 0,\n  \"unrelated\": true\n}\n";

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]);
        Files.createDirectory(root);
        roundTrip(root.resolve("round-trip"));
        interruptedRestore(root.resolve("interrupted-restore"));
        rejectsConflict(root.resolve("conflict"));
        rejectsCorruptBackup(root.resolve("corrupt-backup"));
        rejectsUnexpectedSeasonBackup(root.resolve("unexpected-season-backup"));
        if (args.length > 1) {
            restorationFiles(root.resolve("restoration-files"), Path.of(args[1]), false);
            restorationFiles(root.resolve("interrupted-restoration-files"), Path.of(args[1]), true);
        }
        System.out.println("PASS: seasonal hub transaction preserves old and seasonal worlds and unrelated data.");
    }

    private static void restorationFiles(Path root, Path weatherJar, boolean interrupted) throws Exception {
        Fixture f = setup(root, false);
        HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS);
        Path definition = root.resolve(Path.of("config", "paxi", "datapacks",
            "gangs_christmas_hub", "data", "gangs", "dimension", "hub.json"));
        Files.createDirectories(definition.getParent());
        byte[] holiday = "holiday definition".getBytes(StandardCharsets.UTF_8);
        byte[] original = "original definition".getBytes(StandardCharsets.UTF_8);
        Files.write(definition, holiday);
        expectFailure(() -> HubSeasonRestore.restore(root, holiday, original));
        require(Files.readString(f.hub.resolve("region.mca")).equals("holiday"), "Missing mod changed hub");
        Files.createDirectories(root.resolve("mods"));
        Files.copy(weatherJar, root.resolve(Path.of("mods", "gangshubweather-1.0.0.jar")));
        Files.writeString(f.hub.resolve("region.mca"), "seasonal edit");
        if (interrupted) HubSeasonWorld.restore(root);
        HubSeasonRestore.restore(root, holiday, original);
        require(Files.readString(f.hub.resolve("region.mca")).equals("original"), "Original hub not restored");
        require(Files.readString(definition).equals("original definition"), "Definition not restored");
        require(!Files.exists(root.resolve(Path.of("mods", "gangshubweather-1.0.0.jar"))),
            "Weather mod remains installed");
        require(Files.exists(root.resolve(Path.of("backups", "christmas-hub", "restore", "files",
            "originals", "mods", "gangshubweather-1.0.0.jar"))), "Weather mod was not backed up");
        HubSeasonRestore.restore(root, holiday, original);
        require(Files.readString(root.resolve(Path.of("backups", "christmas-hub", "christmas-hub", "region.mca")))
            .equals("seasonal edit"), "Restoration replay lost seasonal edits");
        Files.writeString(definition, "unexpected definition");
        expectFailure(() -> HubSeasonRestore.restore(root, holiday, original));
        require(Files.readString(definition).equals("unexpected definition"), "Replay overwrote a changed definition");
    }

    private static void roundTrip(Path root) throws Exception {
        Fixture f = setup(root, false);
        Path install = root.resolve(Path.of("backups", "christmas-hub", "install"));
        Files.createDirectories(install);
        Files.writeString(install.resolve("started.tmp"), "partial");
        HubSeasonWorld.preflight(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS);
        require(Files.readString(f.hub.resolve("region.mca")).equals("original"), "Preflight changed hub");
        require(Files.readString(install.resolve("started.tmp")).equals("partial"), "Preflight changed journal");
        HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS);
        require(Files.readString(f.hub.resolve("region.mca")).equals("holiday"), "Holiday hub missing");
        require(HubWaystoneRegistry.worldUuids(Files.readAllBytes(f.waystones), HUB).size() == 1,
            "Holiday waystone missing");
        HolidayFurnitureRegistry.requireMappings(Files.readAllBytes(f.furniture), MAPPINGS);
        Files.writeString(f.hub.resolve("region.mca"), "seasonal edit");
        Files.writeString(f.config, Files.readString(f.config).replace("\"unrelated\": true", "\"unrelated\": false"));
        byte[] newRsw = HubWaystoneRegistryTest.fixture(List.of(
            new HubWaystoneRegistryTest.Waystone(RSW, 3, "existing"),
            new HubWaystoneRegistryTest.Waystone(RSW, 5, "new")), "season");
        Files.write(f.waystones, HubWaystoneRegistry.replaceWorldRecords(Files.readAllBytes(f.waystones), newRsw, RSW));
        HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS);
        require(Files.readString(f.hub.resolve("region.mca")).equals("seasonal edit"), "Replay overwrote hub");
        expectFailure(() -> HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.originalWaystones, MAPPINGS));
        HubSeasonWorld.restore(root);
        require(Files.readString(f.hub.resolve("region.mca")).equals("original"), "Original hub not restored");
        require(Files.readString(root.resolve(Path.of("backups", "christmas-hub", "christmas-hub", "region.mca")))
            .equals("seasonal edit"), "Seasonal edits not backed up");
        require(HubWaystoneRegistry.worldUuids(Files.readAllBytes(f.waystones), HUB)
            .equals(HubWaystoneRegistry.worldUuids(f.originalWaystones, HUB)), "Original waystones not restored");
        require(HubWaystoneRegistry.worldUuids(Files.readAllBytes(f.waystones), RSW).size() == 2,
            "Seasonal RSW waystone lost");
        require(Files.readString(f.config).contains("\"unrelated\": false"), "Later config edit lost");
        require(Files.readString(f.config).contains("\"hubTeleportY\": 68"), "Original arrival not restored");
        HolidayFurnitureRegistry.requireMappings(Files.readAllBytes(f.furniture), MAPPINGS);
        HubSeasonWorld.restore(root);
        expectFailure(() -> HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS));
    }

    private static void interruptedRestore(Path root) throws Exception {
        Fixture f = setup(root, false);
        HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS);
        Path backup = root.resolve(Path.of("backups", "christmas-hub"));
        Path original = backup.resolve("original-hub");
        String oldHash = HubDirectorySwap.treeHash(original);
        String seasonHash = HubDirectorySwap.treeHash(f.hub);
        Files.createDirectories(backup.resolve("restore"));
        Path stage = backup.resolve("restore-stage");
        HubDirectoryCopy.copy(original, stage, backup.resolve("restore-scratch"), oldHash);
        Files.writeString(backup.resolve(Path.of("restore", "hub-swap")),
            seasonHash + "\n" + oldHash + "\n", StandardCharsets.US_ASCII);
        Files.move(f.hub, backup.resolve("christmas-hub"), StandardCopyOption.ATOMIC_MOVE);
        HubSeasonWorld.restore(root);
        require(HubDirectorySwap.treeHash(f.hub).equals(oldHash), "Interrupted restore failed");
        require(HubDirectorySwap.treeHash(backup.resolve("christmas-hub")).equals(seasonHash),
            "Interrupted restore lost seasonal hub");
    }

    private static void rejectsConflict(Path root) throws Exception {
        Fixture f = setup(root, true);
        expectFailure(() -> HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS));
        require(Files.readString(f.hub.resolve("region.mca")).equals("original"), "Conflict changed hub");
        require(java.util.Arrays.equals(Files.readAllBytes(f.waystones), f.originalWaystones),
            "Conflict changed waystones");
        require(Files.readString(f.config).equals(CONFIG), "Conflict changed config");
        require(!Files.exists(root.resolve(Path.of("backups", "christmas-hub", "original-hub"))),
            "Conflict moved hub");
    }

    private static void rejectsCorruptBackup(Path root) throws Exception {
        Fixture f = setup(root, false);
        HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS);
        Files.writeString(root.resolve(Path.of("backups", "christmas-hub", "original-hub", "region.mca")), "corrupt");
        expectFailure(() -> HubSeasonWorld.restore(root));
        require(Files.readString(f.hub.resolve("region.mca")).equals("holiday"), "Corrupt backup replaced hub");
        require(Files.readString(f.config).contains("\"hubTeleportY\": 61"), "Corrupt backup changed arrival");
    }

    private static void rejectsUnexpectedSeasonBackup(Path root) throws Exception {
        Fixture f = setup(root, false);
        HubSeasonWorld.install(root, f.candidate, f.candidateHash, f.holiday, MAPPINGS);
        Files.createDirectory(root.resolve(Path.of("backups", "christmas-hub", "christmas-hub")));
        expectFailure(() -> HubSeasonWorld.restore(root));
        require(Files.readString(f.hub.resolve("region.mca")).equals("holiday"), "Conflict replaced hub");
        require(Files.readString(f.config).contains("\"hubTeleportY\": 61"), "Conflict changed arrival");
    }

    private static Fixture setup(Path root, boolean conflict) throws Exception {
        Path hub = root.resolve(Path.of("world", "dimensions", "gangs", "hub"));
        Path data = root.resolve(Path.of("world", "data"));
        Path config = root.resolve(Path.of("config", "goldclaim.json"));
        Path candidate = root.resolve("candidate");
        Files.createDirectories(hub);
        Files.createDirectories(data);
        Files.createDirectories(config.getParent());
        Files.createDirectory(candidate);
        Files.writeString(hub.resolve("region.mca"), "original");
        Files.writeString(candidate.resolve("region.mca"), "holiday");
        Files.writeString(config, CONFIG);
        byte[] original = HubWaystoneRegistryTest.fixture(List.of(
            new HubWaystoneRegistryTest.Waystone(HUB, 1, "old"),
            new HubWaystoneRegistryTest.Waystone(RSW, 3, "existing")), "original");
        byte[] holiday = HubWaystoneRegistryTest.fixture(List.of(
            new HubWaystoneRegistryTest.Waystone(HUB, 4, "holiday")), "holiday");
        Path waystones = data.resolve("waystones.dat");
        Path furniture = data.resolve("immersive_furniture.dat");
        Files.write(waystones, original);
        Files.write(furniture, HolidayFurnitureRegistryTest.fixture(
            Map.of("a".repeat(64), conflict ? 121 : 0)));
        return new Fixture(hub, candidate, HubDirectorySwap.treeHash(candidate), waystones, furniture, config,
            original, holiday);
    }

    private static void expectFailure(Action action) throws Exception {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected transaction to fail");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private record Fixture(Path hub, Path candidate, String candidateHash, Path waystones, Path furniture,
            Path config, byte[] originalWaystones, byte[] holiday) {}

    private interface Action {
        void run() throws Exception;
    }
}
