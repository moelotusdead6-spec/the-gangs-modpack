import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ChristmasHubPayloadBuilder {
    private static final String WAYSTONES_HASH = "1706df90d42404db4f49248fb09f977a1decd63617167db6377247338f6e8a38";
    private static final String[] MODS = {
        "Cobblemon-fabric-1.5.2+1.20.1.jar",
        "Item_Obliterator-MC1.20.1-Fabric_Quilt-2.3.0.jar",
        "gangsplushies-1.0.11-base-preview.jar", "gangshop-1.0.16.jar", "gangshubweather-1.0.0.jar"
    };
    private static final String[] CONFIGS = {
        "config/cobblemon/main.json", "config/cobblemon/starters.json",
        "config/gangsplushies/rules.json", "config/item_obliterator.json5"
    };

    public static void main(String[] args) throws Exception {
        if (args.length != 7) throw new IllegalArgumentException(
            "Expected repo, hub, waystones, furniture, fixture, furniture properties, output directory");
        Path repo = Path.of(args[0]).toAbsolutePath().normalize();
        Path hub = Path.of(args[1]).toAbsolutePath().normalize();
        Path waystones = Path.of(args[2]).toAbsolutePath().normalize();
        Path furniture = Path.of(args[3]).toAbsolutePath().normalize();
        Path fixture = Path.of(args[4]).toAbsolutePath().normalize();
        Path furnitureProperties = Path.of(args[5]).toAbsolutePath().normalize();
        Path output = Path.of(args[6]).toAbsolutePath().normalize();
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Output already exists: " + output);
        }
        String hubHash = HubDirectorySwap.treeHash(hub);
        HubSeasonFiles.check(waystones, WAYSTONES_HASH);
        Map<String, Path> sources = new TreeMap<>();
        Map<String, String> files = new TreeMap<>();
        Map<String, String> archive = new TreeMap<>();
        try (var paths = Files.walk(hub)) {
            for (Path path : paths.toList()) {
                if (path.equals(hub)) continue;
                String name = "hub/" + hub.relativize(path).toString().replace('\\', '/');
                if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
                    archive.put(name + "/", "directory");
                } else {
                    addSource(sources, name, path);
                }
            }
        }
        addSource(sources, "meta/waystones.dat", waystones);
        for (String mod : MODS) addFile(sources, files, "mods/" + mod, fixture.resolve("mods").resolve(mod));
        for (String config : CONFIGS) {
            Path source = repo.resolve(config);
            requireSame(source, fixture.resolve(config));
            addFile(sources, files, config, source);
        }
        Path datapack = repo.resolve(Path.of("sources", "gangshubweather", "datapack"));
        try (var paths = Files.walk(datapack)) {
            for (Path path : paths.filter(p -> !Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)).toList()) {
                String relative = datapack.relativize(path).toString().replace('\\', '/');
                requireSame(path, fixture.resolve(Path.of("config", "paxi", "datapacks", "gangs_holiday"))
                    .resolve(relative));
                addFile(sources, files, "config/paxi/datapacks/gangs_christmas_hub/" + relative, path);
            }
        }
        try (var paths = Files.list(furniture)) {
            for (Path path : paths.toList()) {
                addFile(sources, files, "world/immersive_furniture/hash/" + path.getFileName(), path);
            }
        }
        Properties mappings = new Properties();
        try (InputStream input = Files.newInputStream(furnitureProperties)) {
            mappings.load(input);
        }
        Map<String, Integer> furnitureIds = new TreeMap<>();
        for (String name : mappings.stringPropertyNames()) {
            furnitureIds.put(name, Integer.parseInt(mappings.getProperty(name)));
        }
        for (var entry : sources.entrySet()) archive.put(entry.getKey(), hash(entry.getValue()));
        ChristmasHubRestart.validateManifest(files, archive, furnitureIds);
        Files.createDirectory(output);
        Path zipPath = output.resolve("christmas-hub-2026-payload.zip");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(zipPath, StandardOpenOption.CREATE_NEW))) {
            for (String name : archive.keySet()) {
                zip.putNextEntry(new ZipEntry(name));
                Path source = sources.get(name);
                if (source != null) {
                    try (InputStream input = Files.newInputStream(source)) {
                        input.transferTo(zip);
                    }
                    HubSeasonFiles.check(source, archive.get(name));
                }
                zip.closeEntry();
            }
        }
        if (!HubDirectorySwap.treeHash(hub).equals(hubHash)) {
            throw new IllegalStateException("Hub changed while packaging");
        }
        Properties manifest = new Properties();
        manifest.setProperty("archive.sha256", hash(zipPath));
        manifest.setProperty("hub.sha256", hubHash);
        files.forEach((name, hash) -> manifest.setProperty("file." + name, hash));
        archive.forEach((name, hash) -> manifest.setProperty("entry." + name, hash));
        furnitureIds.forEach((name, id) -> manifest.setProperty("furniture." + name, id.toString()));
        try (OutputStream out = Files.newOutputStream(output.resolve("manifest.properties"), StandardOpenOption.CREATE_NEW)) {
            manifest.store(out, "Private Christmas hub payload");
        }
        System.out.println("Payload SHA-256: " + manifest.getProperty("archive.sha256"));
        System.out.println("Hub tree SHA-256: " + hubHash);
        System.out.println("Payload entries: " + archive.size());
    }

    private static void addFile(Map<String, Path> sources, Map<String, String> files, String name, Path path)
            throws Exception {
        addSource(sources, "files/" + name, path);
        if (files.put(name, hash(path)) != null) throw new IllegalStateException("Duplicate target: " + name);
    }

    private static void addSource(Map<String, Path> sources, String name, Path path) {
        HubSeasonFiles.relative(name);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || sources.put(name, path) != null) {
            throw new IllegalStateException("Invalid or duplicate payload file: " + path);
        }
    }

    private static void requireSame(Path first, Path second) throws Exception {
        if (!hash(first).equals(hash(second))) throw new IllegalStateException("Untested payload file: " + first);
    }

    private static String hash(Path path) throws Exception {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing payload file: " + path);
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[65536];
            for (int n; (n = input.read(buffer)) != -1;) digest.update(buffer, 0, n);
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
