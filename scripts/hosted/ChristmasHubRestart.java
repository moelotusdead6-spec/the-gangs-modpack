import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public final class ChristmasHubRestart {
    private static final String RESOURCE = "/christmas-hub-2026-payload/manifest.properties";
    private static final Path BACKUP = Path.of("backups", "christmas-hub");
    private static final String ARCHIVE = "christmas-hub-2026-payload.zip";
    private static final String OLD_SHOP = "mods/gangshop-1.0.14.jar";
    private static final String OLD_SHOP_HASH = "77670b782078e88873b8159a92934a7d51ae2d8374a9fb119c409591742ef46c";
    private static final Map<String, String> TESTED_MODS = Map.of(
        "mods/Cobblemon-fabric-1.5.2+1.20.1.jar", "b8d32ec082856360de09bceee6b82dcb6abac3569ed62a1a8c9c95f96db68591",
        "mods/Item_Obliterator-MC1.20.1-Fabric_Quilt-2.3.0.jar", "64bf81726963996f1c3e1404e9058c352daf6bcdf96f931f75da66a2869cb9c2",
        "mods/gangsplushies-1.0.11-base-preview.jar", "e8451236e5a0dec358e2e4a3394d02861b546e0870c38c9d574cdf0c2f9ce2cd",
        "mods/gangshop-1.0.16.jar", "50277f6d843113f80877f9b0ab296fd8188b9df8ee60783d9609f851aa8a1720",
        "mods/gangshubweather-1.0.0.jar", "23c228ee565e3b81905e9c0fe809e31d21a9029dbf216d0131833b145928d46c");
    private static final Map<String, Integer> FURNITURE = Map.of(
        "08bf92d118904a6e5330860707fc2a0246776f71136646e67d83c62fa6ba79e1", 121,
        "b384dbac5547ea044a0b306285c5a77da741790fd53d9563d62e5323212ff93f", 122,
        "ea9043bfab0b320ca1ba58441af0386bbcc035d73f5e9f2bbaf77dcddadb35b8", 123,
        "a9a6ef8c8f98bfbfda709984f4d38e88147371ee6e9cdcb20afb209f19684252", 124,
        "9ed621e93a8694964a07a4f091363db646976bba2eb866d716de0e4a196f3a80", 125,
        "e4387514dd09bb1c9635c102a66b2288200d48e26f252ba29acc0f0c2c973efb", 126,
        "6fb0112c51320d9bcf5602562894bb4e672c36de7712ea41e3652c84e6615dfb", 127);
    private static final Map<String, String> PREREQUISITES = Map.of(
        "fabric-server-launch.jar", "6f921315fe2f570c331ca877d1e815c29b93fdc4ad04ce0f0f5cdf4300710028",
        "gangs-gems-sale-restart-0.1.4.jar", "92fcec1bf449ccfb82fc6f5b86238e66b54fd11910f0e820f4e53227e177e666",
        "mods/goldclaim-1.0.80.jar", "4b2e52d619bd59691b994edf872194151f89c3e18742e825f42b5f745cde6eed",
        "mods/Multiworld-Fabric-1.20.1.jar", "de3d8a33d891051f6dd6fa736ca607c49b7e91386a09390e2ac553bee803f1b5",
        "mods/Necronomicon-Fabric-1.6.0+1.20.1.jar", "8239b393bfc5a7fd3209713745c88e6da13859cf3e64a36d175c7dc5a8519e60",
        "mods/fabric-api-0.92.12+1.20.1.jar", "4197ff4fbdac13cffccd267c1bc59e9fbabb2b5683a9d5f8023f4b5ea16a1c1e",
        "mods/amwplushies-fabric-1.20.1-4.4.01.jar", "e09ff91a882e67ce358da6a932df8ea306df9e4d9c77ac5ffa03f1994c5f0499",
        "mods/gangsgems-0.1.4.jar", "5db3bb47464a7cbd70c35908006662c7dd12c3981bb749387dae19c3033ab8c7");
    private static final Set<String> REQUIRED_FILES = Set.of(
        "mods/Cobblemon-fabric-1.5.2+1.20.1.jar",
        "mods/Item_Obliterator-MC1.20.1-Fabric_Quilt-2.3.0.jar",
        "mods/gangsplushies-1.0.11-base-preview.jar",
        "mods/gangshop-1.0.16.jar",
        "mods/gangshubweather-1.0.0.jar",
        "config/cobblemon/main.json",
        "config/cobblemon/starters.json",
        "config/gangsplushies/rules.json",
        "config/item_obliterator.json5",
        "config/paxi/datapacks/gangs_christmas_hub/pack.mcmeta",
        "config/paxi/datapacks/gangs_christmas_hub/data/gangs/dimension/hub.json",
        "config/paxi/datapacks/gangs_christmas_hub/data/gangs/worldgen/biome/hub_void.json",
        "config/paxi/datapacks/gangs_christmas_hub/data/gangssnow/dimension_type/hub.json",
        "config/paxi/datapacks/gangs_christmas_hub/data/gangssnow/worldgen/biome/snowy_void.json");

    public static void main(String[] args) throws Throwable {
        Path root = Path.of(".").toAbsolutePath().normalize();
        Properties manifest = manifest();
        install(root, manifest);
        startFabric(root, args);
    }

    static void startFabric(Path root, String[] args) throws Throwable {
        System.setProperty("log4j.configurationFile", root.resolve("log4j2-server.xml").toString());
        String main;
        try (JarFile launcher = new JarFile(root.resolve("fabric-server-launch.jar").toFile())) {
            main = launcher.getManifest().getMainAttributes().getValue("Main-Class");
        }
        if (main == null || !main.startsWith("net.fabricmc.")) throw new IllegalStateException("Invalid Fabric launcher");
        System.setProperty("java.class.path", root.resolve("fabric-server-launch.jar").toString());
        try {
            Class.forName(main).getMethod("main", String[].class).invoke(null, (Object) args);
        } catch (java.lang.reflect.InvocationTargetException failure) {
            throw failure.getCause();
        }
    }

    static void install(Path root, Properties manifest) throws Exception {
        root = root.toAbsolutePath().normalize();
        Map<String, String> files = entries(manifest, "file.");
        Map<String, String> archiveEntries = entries(manifest, "entry.");
        Map<String, Integer> furniture = new TreeMap<>();
        for (var entry : entries(manifest, "furniture.").entrySet()) {
            furniture.put(entry.getKey(), Integer.parseInt(entry.getValue()));
        }
        validateManifest(files, archiveEntries, furniture);
        Path backup = root.resolve(BACKUP);
        Path payload = backup.resolve("payload");
        Path candidate = payload.resolve("hub");
        Path fileJournal = backup.resolve("files");
        Path worldStarted = backup.resolve(Path.of("install", "started"));
        for (String directory : new String[] {
                "backups/christmas-hub", "world", "world/data", "world/dimensions/gangs",
                "config", "config/goldclaim", "config/multiworld", "mods" }) {
            HubSeasonFiles.checkParents(root, root.resolve(directory));
        }
        Path worldLock = root.resolve(Path.of("world", "session.lock"));
        if (!Files.isRegularFile(worldLock, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing or invalid world lock");
        }
        try (var channel = FileChannel.open(worldLock, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            if (lock == null) throw new IllegalStateException("World is still running");
            for (var entry : PREREQUISITES.entrySet()) {
                Path path = root.resolve(entry.getKey());
                HubSeasonFiles.checkParents(root, path.getParent());
                HubSeasonFiles.check(path, entry.getValue());
            }
            HubSeasonFiles.checkParents(root, root.resolve(Path.of("backups", "gangsgems-sale-0.1.4")));
            HubSeasonFiles.checkParents(root, root.resolve(Path.of("backups", "commands-1.0.0")));
            requireText(root.resolve(Path.of("backups", "gangsgems-sale-0.1.4", "APPLIED.txt")),
                "Gang Gems 0.1.4 installed; previous mod backed up.\n");
            requireText(root.resolve(Path.of("backups", "commands-1.0.0", "APPLIED.txt")),
                "Command updates installed; previous mods backed up.\n");
            rejectDuplicateMods(root, files.keySet());
            if (!Files.exists(worldStarted, LinkOption.NOFOLLOW_LINKS)) preflightReferences(root);
            HubSeasonArchive.extract(root, root.resolve(ARCHIVE), manifest.getProperty("archive.sha256"), payload,
                archiveEntries, Files.exists(worldStarted, LinkOption.NOFOLLOW_LINKS));
            byte[] waystones = Files.readAllBytes(payload.resolve(Path.of("meta", "waystones.dat")));
            Map<String, String> replaced = Map.of(OLD_SHOP, OLD_SHOP_HASH);
            HubSeasonFiles.preflight(root, payload.resolve("files"), fileJournal, files, replaced);
            HubSeasonWorld.preflight(root, candidate, manifest.getProperty("hub.sha256"), waystones, furniture);
            HubSeasonFiles.install(root, payload.resolve("files"), fileJournal, files, replaced);
            HubSeasonWorld.install(root, candidate, manifest.getProperty("hub.sha256"), waystones, furniture);
            System.out.println("[ChristmasHubRestart] Holiday files and hub installed; originals retained.");
        }
    }

    static void validateManifest(Map<String, String> files, Map<String, String> archive,
            Map<String, Integer> furniture) {
        for (String required : REQUIRED_FILES) {
            if (!files.containsKey(required)) throw new IllegalStateException("Missing holiday file: " + required);
        }
        for (var entry : TESTED_MODS.entrySet()) {
            if (!entry.getValue().equals(files.get(entry.getKey()))) {
                throw new IllegalStateException("Untested holiday mod: " + entry.getKey());
            }
        }
        int models = 0;
        for (String name : files.keySet()) {
            if (!REQUIRED_FILES.contains(name)) {
                if (!name.matches("world/immersive_furniture/hash/[0-9a-f]{64}\\.nbt")) {
                    throw new IllegalStateException("Unexpected holiday file: " + name);
                }
                models++;
            }
            if (!files.get(name).equals(archive.get("files/" + name))) {
                throw new IllegalStateException("Holiday file is not pinned in archive: " + name);
            }
        }
        if (models != 172 || !furniture.equals(FURNITURE) || !archive.containsKey("meta/waystones.dat")) {
            throw new IllegalStateException("Incomplete holiday world payload");
        }
        for (String name : archive.keySet()) {
            if (!name.startsWith("hub/") && !name.equals("meta/waystones.dat")
                    && !(name.startsWith("files/") && files.containsKey(name.substring(6)))) {
                throw new IllegalStateException("Unexpected archive entry: " + name);
            }
        }
    }

    private static void preflightReferences(Path root) throws Exception {
        String portals = readText(root.resolve(Path.of("config", "goldclaim", "claim-portals.json")));
        if (!portals.matches("\\s*\\{\\s*\"portals\"\\s*:\\s*\\[\\s*]\\s*}\\s*")) {
            throw new IllegalStateException("Claim portals need review before replacing the hub");
        }
        for (Path path : new Path[] {
                root.resolve(Path.of("config", "goldclaim", "player-homes.json")),
                root.resolve(Path.of("config", "multiworld", "portals.yml")) }) {
            String text = readText(path).replaceAll("(?i)\\\\u003a", ":");
            if (text.toLowerCase(java.util.Locale.ROOT).contains("gangs:hub")) {
                throw new IllegalStateException("Hub reference requires review: " + path);
            }
        }
    }

    private static void rejectDuplicateMods(Path root, Set<String> additions) throws Exception {
        Pattern id = Pattern.compile("\"id\"\\s*:\\s*\"(gangshop|cobblemon|gangsplushies|item_obliterator|gangshubweather)\"");
        try (var paths = Files.list(root.resolve("mods"))) {
            for (Path path : paths.filter(p -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT)
                    .endsWith(".jar")).toList()) {
                String name = "mods/" + path.getFileName();
                if (name.equals(OLD_SHOP) || additions.contains(name)) continue;
                try (JarFile jar = new JarFile(path.toFile())) {
                    var entry = jar.getJarEntry("fabric.mod.json");
                    if (entry == null) continue;
                    try (InputStream input = jar.getInputStream(entry)) {
                        if (id.matcher(new String(input.readNBytes(1048577), StandardCharsets.UTF_8)).find()) {
                            throw new IllegalStateException("Unexpected managed mod: " + name);
                        }
                    }
                }
            }
        }
    }

    private static String readText(Path path) throws Exception {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > 16L * 1024 * 1024) {
            throw new IllegalStateException("Missing or invalid preflight file: " + path);
        }
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static void requireText(Path path, String expected) throws Exception {
        if (!readText(path).equals(expected)) throw new IllegalStateException("Predecessor marker changed: " + path);
    }

    private static Map<String, String> entries(Properties manifest, String prefix) {
        Map<String, String> result = new TreeMap<>();
        for (String key : manifest.stringPropertyNames()) {
            if (key.startsWith(prefix)) result.put(key.substring(prefix.length()), manifest.getProperty(key));
        }
        return result;
    }

    private static Properties manifest() throws Exception {
        Properties result = new Properties();
        try (InputStream input = ChristmasHubRestart.class.getResourceAsStream(RESOURCE)) {
            if (input == null) throw new IllegalStateException("Missing holiday manifest");
            result.load(input);
        }
        return result;
    }
}
