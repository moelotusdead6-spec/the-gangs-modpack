import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

final class HubSeasonWorld {
    private static final String HUB = "gangs:hub";

    // The caller must hold the world lock and must not start the server after any failure.
    static void install(Path root, Path candidate, String candidateHash, byte[] waystones,
            Map<String, Integer> furniture) throws Exception {
        Paths p = new Paths(root);
        preflight(root, candidate, candidateHash, waystones, furniture);
        String identity = identity(candidateHash, waystones, furniture);
        Path started = p.install.resolve("started");
        if (!Files.exists(started, LinkOption.NOFOLLOW_LINKS)) {
            Files.createDirectories(p.install);
            Files.deleteIfExists(p.install.resolve("started.tmp"));
            writeStarted(started, identity);
        }
        HubWaystoneUpdate.install(p.waystones, p.install.resolve("waystones"), waystones);
        HubAtomicFileUpdate.update(p.furniture, p.install.resolve("furniture"),
            original -> HolidayFurnitureRegistry.merge(original, furniture));
        HubAtomicFileUpdate.update(p.config, p.install.resolve("config"),
            original -> HubConfigUpdate.holiday(new String(original, StandardCharsets.UTF_8))
                .getBytes(StandardCharsets.UTF_8));
        HubDirectorySwap.swap(p.hub, candidate, p.originalHub, p.install.resolve("hub-swap"), candidateHash);
    }

    static void preflight(Path root, Path candidate, String candidateHash, byte[] waystones,
            Map<String, Integer> furniture) throws Exception {
        Paths p = new Paths(root);
        if (Files.exists(p.restore, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Holiday restoration has already started");
        }
        String identity = identity(candidateHash, waystones, furniture);
        Path started = p.install.resolve("started");
        if (!Files.exists(started, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(p.install, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isDirectory(p.install, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalStateException("Invalid installation journal");
                }
                try (var entries = Files.list(p.install)) {
                    for (Path entry : entries.toList()) {
                        if (!entry.getFileName().toString().equals("started.tmp")
                                || !Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                            throw new IllegalStateException("Unexpected installation journal entry");
                        }
                    }
                }
            }
            candidate = candidate.toAbsolutePath().normalize();
            if (candidate.startsWith(p.hub) || p.hub.startsWith(candidate)
                    || candidate.startsWith(p.originalHub) || p.originalHub.startsWith(candidate)
                    || p.install.resolve("hub-swap").startsWith(candidate)) {
                throw new IllegalArgumentException("Holiday hub paths overlap");
            }
            if (Files.exists(p.originalHub, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Unexpected original hub backup");
            }
            if (!HubDirectorySwap.treeHash(candidate).equals(candidateHash)) {
                throw new IllegalStateException("Holiday hub payload changed");
            }
            HubDirectorySwap.treeHash(p.hub);
            HubWaystoneRegistry.replaceWorldRecords(read(p.waystones), waystones, HUB);
            HolidayFurnitureRegistry.merge(read(p.furniture), furniture);
            HubConfigUpdate.holiday(new String(read(p.config), StandardCharsets.UTF_8));
        } else if (!Files.isRegularFile(started, LinkOption.NOFOLLOW_LINKS)
                || !Files.readString(started, StandardCharsets.US_ASCII).equals(identity)) {
            throw new IllegalStateException("Installation payload changed");
        }
    }

    // Furniture additions are retained: other builds may use them during the season.
    static void restore(Path root) throws Exception {
        Paths p = new Paths(root);
        String originalHash = HubDirectorySwap.verifiedBackupHash(p.originalHub, p.install.resolve("hub-swap"));
        HubAtomicFileUpdate.verifiedOriginal(p.install.resolve("waystones"));
        HubAtomicFileUpdate.verifiedOriginal(p.install.resolve("furniture"));
        HubAtomicFileUpdate.verifiedOriginal(p.install.resolve("config"));
        Files.createDirectories(p.restore);
        Path swap = p.restore.resolve("hub-swap");
        Path marker = swap.resolveSibling(swap.getFileName() + ".applied");
        if (Files.exists(p.seasonalHub, LinkOption.NOFOLLOW_LINKS)
                && !Files.isRegularFile(swap, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Unexpected seasonal hub backup");
        }
        if (!Files.exists(p.seasonalHub, LinkOption.NOFOLLOW_LINKS)
                && !Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) {
            HubDirectoryCopy.copy(p.originalHub, p.restoreStage, p.restoreScratch, originalHash);
        }
        HubWaystoneUpdate.restore(p.waystones, p.install.resolve("waystones"), p.restore.resolve("waystones"));
        HubAtomicFileUpdate.update(p.config, p.restore.resolve("config"),
            original -> HubConfigUpdate.restore(new String(original, StandardCharsets.UTF_8))
                .getBytes(StandardCharsets.UTF_8));
        HubDirectorySwap.swap(p.hub, p.restoreStage, p.seasonalHub, swap, originalHash);
    }

    private static String identity(String candidateHash, byte[] waystones, Map<String, Integer> furniture)
            throws Exception {
        if (candidateHash == null || !candidateHash.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Invalid holiday hub hash");
        }
        var digest = MessageDigest.getInstance("SHA-256");
        digest.update(waystones);
        StringBuilder text = new StringBuilder(candidateHash).append('\n')
            .append(HexFormat.of().formatHex(digest.digest())).append('\n');
        for (var entry : new TreeMap<>(furniture).entrySet()) {
            text.append(entry.getKey()).append('=').append(entry.getValue()).append('\n');
        }
        return text.toString();
    }

    private static void writeStarted(Path target, String value) throws Exception {
        Path temp = target.resolveSibling("started.tmp");
        try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer data = ByteBuffer.wrap(value.getBytes(StandardCharsets.US_ASCII));
            while (data.hasRemaining()) channel.write(data);
            channel.force(true);
        }
        Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
    }

    private static byte[] read(Path path) throws Exception {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > 16L * 1024 * 1024) {
            throw new IllegalStateException("Missing, invalid or oversized file: " + path);
        }
        return Files.readAllBytes(path);
    }

    private static final class Paths {
        final Path hub;
        final Path waystones;
        final Path furniture;
        final Path config;
        final Path install;
        final Path restore;
        final Path originalHub;
        final Path seasonalHub;
        final Path restoreStage;
        final Path restoreScratch;

        Paths(Path root) {
            root = root.toAbsolutePath().normalize();
            hub = root.resolve(Path.of("world", "dimensions", "gangs", "hub"));
            waystones = root.resolve(Path.of("world", "data", "waystones.dat"));
            furniture = root.resolve(Path.of("world", "data", "immersive_furniture.dat"));
            config = root.resolve(Path.of("config", "goldclaim.json"));
            Path backup = root.resolve(Path.of("backups", "christmas-hub"));
            install = backup.resolve("install");
            restore = backup.resolve("restore");
            originalHub = backup.resolve("original-hub");
            seasonalHub = backup.resolve("christmas-hub");
            restoreStage = backup.resolve("restore-stage");
            restoreScratch = backup.resolve("restore-scratch");
        }
    }
}
