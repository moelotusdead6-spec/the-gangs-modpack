import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.ZipFile;

final class HubSeasonArchive {
    private static final long MAX_ENTRY_BYTES = 128L * 1024 * 1024;
    private static final long MAX_TOTAL_BYTES = 512L * 1024 * 1024;

    static void extract(Path root, Path archive, String archiveHash, Path destination,
            Map<String, String> entries, boolean hubAlreadyPrepared) throws Exception {
        root = root.toAbsolutePath().normalize();
        destination = destination.toAbsolutePath().normalize();
        if (!destination.startsWith(root) || destination.equals(root)) {
            throw new IllegalArgumentException("Invalid payload extraction directory");
        }
        HubSeasonFiles.check(archive, archiveHash);
        HubSeasonFiles.checkParents(root, destination.getParent());
        String identity = "Christmas payload " + archiveHash + "\n";
        Path started = destination.resolve("started");
        if (!Files.exists(started, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isDirectory(destination, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalStateException("Invalid payload directory");
                }
                try (var existing = Files.list(destination)) {
                    for (Path entry : existing.toList()) {
                        if (!entry.getFileName().toString().equals("started.tmp")
                                || !Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                            throw new IllegalStateException("Unexpected payload directory content");
                        }
                    }
                }
            }
            Files.createDirectories(destination);
            Files.deleteIfExists(destination.resolve("started.tmp"));
            writeStarted(started, identity);
        }
        if (!Files.isRegularFile(started, LinkOption.NOFOLLOW_LINKS)
                || !Files.readString(started, StandardCharsets.US_ASCII).equals(identity)) {
            throw new IllegalStateException("Payload archive changed");
        }
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            Set<String> seen = new HashSet<>();
            long total = 0;
            var zipEntries = zip.entries();
            while (zipEntries.hasMoreElements()) {
                var entry = zipEntries.nextElement();
                String name = entry.getName();
                HubSeasonFiles.relative(entry.isDirectory() ? name.substring(0, name.length() - 1) : name);
                if (!entries.containsKey(name) || !seen.add(name)
                        || entry.getSize() < 0 || entry.getSize() > MAX_ENTRY_BYTES) {
                    throw new IllegalStateException("Unexpected payload archive entry: " + name);
                }
                if (entry.isDirectory() && (!name.startsWith("hub/") || entry.getSize() != 0
                        || !"directory".equals(entries.get(name)))) {
                    throw new IllegalStateException("Unexpected payload directory: " + name);
                }
                total += entry.getSize();
                if (total > MAX_TOTAL_BYTES) throw new IllegalStateException("Payload archive is too large");
            }
            if (!seen.equals(entries.keySet())) throw new IllegalStateException("Incomplete payload archive");
            for (var item : new TreeMap<>(entries).entrySet()) {
                if (hubAlreadyPrepared && item.getKey().startsWith("hub/")) continue;
                if (item.getKey().endsWith("/")) {
                    Path directory = destination.resolve(HubSeasonFiles.relative(
                        item.getKey().substring(0, item.getKey().length() - 1)));
                    HubSeasonFiles.checkParents(destination, directory);
                    Files.createDirectories(directory);
                    HubSeasonFiles.checkParents(destination, directory);
                    continue;
                }
                Path target = destination.resolve(HubSeasonFiles.relative(item.getKey()));
                HubSeasonFiles.checkParents(destination, target.getParent());
                if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                    HubSeasonFiles.check(target, item.getValue());
                    continue;
                }
                Files.createDirectories(target.getParent());
                HubSeasonFiles.checkParents(destination, target.getParent());
                Path temp = target.resolveSibling(target.getFileName() + ".extract.tmp");
                if (Files.exists(temp, LinkOption.NOFOLLOW_LINKS)) {
                    if (!Files.isRegularFile(temp, LinkOption.NOFOLLOW_LINKS)) {
                        throw new IllegalStateException("Invalid extraction temporary: " + temp);
                    }
                    Files.delete(temp);
                }
                var entry = zip.getEntry(item.getKey());
                long count = 0;
                try (InputStream input = zip.getInputStream(entry);
                     OutputStream output = Files.newOutputStream(temp, StandardOpenOption.CREATE_NEW,
                         StandardOpenOption.WRITE)) {
                    byte[] buffer = new byte[65536];
                    for (int n; (n = input.read(buffer)) != -1;) {
                        count += n;
                        if (count > entry.getSize()) throw new IllegalStateException("Oversized payload entry");
                        output.write(buffer, 0, n);
                    }
                }
                if (count != entry.getSize()) throw new IllegalStateException("Truncated payload entry");
                HubSeasonFiles.check(temp, item.getValue());
                try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                    channel.force(true);
                }
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            }
        }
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
}
