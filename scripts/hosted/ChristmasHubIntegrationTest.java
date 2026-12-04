import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.jar.JarFile;

public final class ChristmasHubIntegrationTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        Path repo = Path.of(args[1]).toAbsolutePath();
        Path fixture = Path.of(args[2]).toAbsolutePath();
        Path zip = Path.of(args[3]).toAbsolutePath();
        Files.createDirectory(root);
        Path mods = root.resolve("mods");
        Path hub = root.resolve(Path.of("world", "dimensions", "gangs", "hub"));
        Path data = root.resolve(Path.of("world", "data"));
        Path config = root.resolve("config");
        Files.createDirectories(mods);
        Files.createDirectories(hub);
        Files.createDirectories(data);
        Files.createDirectories(config.resolve("goldclaim"));
        Files.createDirectories(config.resolve("multiworld"));
        Files.writeString(root.resolve(Path.of("world", "session.lock")), "");
        Files.writeString(hub.resolve("original.mca"), "original hub");
        Files.write(data.resolve("waystones.dat"), HubWaystoneRegistryTest.fixture(List.of(
            new HubWaystoneRegistryTest.Waystone("gangs:hub", 1, "original"),
            new HubWaystoneRegistryTest.Waystone("multiworld:rsw", 3, "other")), "fixture"));
        Files.write(data.resolve("immersive_furniture.dat"),
            HolidayFurnitureRegistryTest.fixture(Map.of("a".repeat(64), 0)));
        Files.writeString(config.resolve("goldclaim.json"), "{\n  \"portalHubDimension\": \"gangs:hub\",\n"
            + "  \"hubTeleportX\": 0,\n  \"hubTeleportY\": 68,\n  \"hubTeleportZ\": 0,\n"
            + "  \"hubTeleportYaw\": 0,\n  \"hubTeleportPitch\": 0\n}\n");
        Files.writeString(config.resolve(Path.of("goldclaim", "claim-portals.json")), "{\"portals\":[]}");
        Files.writeString(config.resolve(Path.of("goldclaim", "player-homes.json")), "{}");
        Files.writeString(config.resolve(Path.of("multiworld", "portals.yml")), "{}");
        for (String file : new String[] {
                "goldclaim-1.0.80.jar", "Multiworld-Fabric-1.20.1.jar",
                "Necronomicon-Fabric-1.6.0+1.20.1.jar", "fabric-api-0.92.12+1.20.1.jar",
                "amwplushies-fabric-1.20.1-4.4.01.jar" }) {
            Files.copy(fixture.resolve("mods").resolve(file), mods.resolve(file));
        }
        Files.copy(repo.resolve(Path.of("artifacts", "gangshop-1.0.14.jar")), mods.resolve("gangshop-1.0.14.jar"));
        Path sale = repo.resolve(Path.of("artifacts", "gangs-gems-sale-restart-0.1.4.jar"));
        Files.copy(sale, root.resolve(sale.getFileName()));
        try (JarFile jar = new JarFile(sale.toFile());
             InputStream input = jar.getInputStream(jar.getJarEntry("gangsgems-sale-0.1.4-payload/gangsgems-0.1.4.jar"))) {
            Files.copy(input, mods.resolve("gangsgems-0.1.4.jar"));
        }
        Files.copy(fixture.resolve("fabric-server-launch.jar"), root.resolve("fabric-server-launch.jar"));
        Path gemsMarker = root.resolve(Path.of("backups", "gangsgems-sale-0.1.4", "APPLIED.txt"));
        Path commandsMarker = root.resolve(Path.of("backups", "commands-1.0.0", "APPLIED.txt"));
        Files.createDirectories(gemsMarker.getParent());
        Files.createDirectories(commandsMarker.getParent());
        Files.writeString(gemsMarker, "Gang Gems 0.1.4 installed; previous mod backed up.\n");
        Files.writeString(commandsMarker, "Command updates installed; previous mods backed up.\n");
        Files.copy(zip, root.resolve("christmas-hub-2026-payload.zip"));
        Properties manifest = new Properties();
        try (InputStream input = ChristmasHubRestart.class.getResourceAsStream(
                "/christmas-hub-2026-payload/manifest.properties")) {
            manifest.load(input);
        }
        Files.writeString(commandsMarker, "invalid");
        expectFailure(() -> ChristmasHubRestart.install(root, manifest));
        require(Files.readString(hub.resolve("original.mca")).equals("original hub"), "Failure changed hub");
        require(!Files.exists(root.resolve(Path.of("backups", "christmas-hub"))), "Failure began installation");
        Files.writeString(commandsMarker, "Command updates installed; previous mods backed up.\n");
        ChristmasHubRestart.install(root, manifest);
        require(HubDirectorySwap.treeHash(hub).equals(manifest.getProperty("hub.sha256")), "Wrong installed hub");
        require(!Files.exists(mods.resolve("gangshop-1.0.14.jar")), "Old shop still installed");
        require(Files.exists(mods.resolve("gangshop-1.0.16.jar")), "New shop missing");
        Path backup = root.resolve(Path.of("backups", "christmas-hub"));
        require(Files.readString(backup.resolve(Path.of("original-hub", "original.mca"))).equals("original hub"),
            "Original hub not backed up");
        Files.delete(backup.resolve(Path.of("files", "applied")));
        ChristmasHubRestart.install(root, manifest);
        Files.writeString(hub.resolve("seasonal-edit.txt"), "keep");
        ChristmasHubRestart.install(root, manifest);
        require(Files.readString(hub.resolve("seasonal-edit.txt")).equals("keep"), "Replay lost seasonal edits");
        byte[] holiday = resource("/christmas-hub-2026-restore/holiday-hub.json");
        byte[] original = resource("/christmas-hub-2026-restore/original-hub.json");
        HubSeasonRestore.restore(root, holiday, original);
        require(Files.readString(hub.resolve("original.mca")).equals("original hub"), "Original hub not restored");
        require(Files.readString(backup.resolve(Path.of("christmas-hub", "seasonal-edit.txt"))).equals("keep"),
            "Seasonal edit not backed up");
        require(!Files.exists(mods.resolve("gangshubweather-1.0.0.jar")), "Weather mod remains installed");
        HubSeasonRestore.restore(root, holiday, original);
        System.out.println("PASS: packaged manifest, full payload, guarded install, replay and restoration.");
    }

    private static byte[] resource(String name) throws Exception {
        try (InputStream input = ChristmasHubRestart.class.getResourceAsStream(name)) {
            if (input == null) throw new IllegalStateException("Missing resource " + name);
            return input.readAllBytes();
        }
    }

    private static void expectFailure(Action action) throws Exception {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected failed preflight");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private interface Action {
        void run() throws Exception;
    }
}
