import java.io.InputStream;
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

final class HubSeasonFiles {
    private static final String APPLIED = "Seasonal files installed.\n";

    // The caller must hold the world lock and must not start the server after any failure.
    static void install(Path root, Path payload, Path journal, Map<String, String> additions,
            Map<String, String> replaced) throws Exception {
        root = root.toAbsolutePath().normalize();
        payload = payload.toAbsolutePath().normalize();
        journal = journal.toAbsolutePath().normalize();
        preflight(root, payload, journal, additions, replaced);
        Path marker = journal.resolve("applied");
        String identity = identity(additions, replaced);
        Path started = journal.resolve("started");
        if (!Files.exists(started, LinkOption.NOFOLLOW_LINKS)) {
            Files.createDirectories(journal);
            Files.deleteIfExists(journal.resolve("started.tmp"));
            writeMarker(started, identity);
        }
        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) return;
        for (var entry : new TreeMap<>(replaced).entrySet()) {
            Path relative = relative(entry.getKey());
            Path backup = journal.resolve("originals").resolve(relative);
            if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                copy(root.resolve(relative), backup, entry.getValue(), root);
            }
        }
        for (var entry : new TreeMap<>(additions).entrySet()) {
            Path relative = relative(entry.getKey());
            Path target = root.resolve(relative);
            if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                copy(payload.resolve(relative), target, entry.getValue(), root);
            }
        }
        for (var entry : new TreeMap<>(replaced).entrySet()) {
            Path old = root.resolve(relative(entry.getKey()));
            if (Files.exists(old, LinkOption.NOFOLLOW_LINKS)) {
                check(old, entry.getValue());
                Files.delete(old);
            }
        }
        writeMarker(marker, identity);
    }

    static void preflight(Path root, Path payload, Path journal, Map<String, String> additions,
            Map<String, String> replaced) throws Exception {
        root = root.toAbsolutePath().normalize();
        payload = payload.toAbsolutePath().normalize();
        journal = journal.toAbsolutePath().normalize();
        if (!journal.startsWith(root) || journal.equals(root) || payload.startsWith(journal)
                || journal.startsWith(payload)) {
            throw new IllegalArgumentException("Invalid seasonal file paths");
        }
        for (String name : additions.keySet()) {
            if (replaced.containsKey(name)) throw new IllegalArgumentException("File is both new and replaced");
        }
        for (var entry : new TreeMap<>(additions).entrySet()) {
            Path relative = relative(entry.getKey());
            Path source = payload.resolve(relative);
            Path target = root.resolve(relative);
            if (target.startsWith(journal) || target.startsWith(payload) || payload.startsWith(target)) {
                throw new IllegalArgumentException("Seasonal file paths overlap");
            }
            checkParents(payload, source.getParent());
            checkParents(root, target.getParent());
            check(source, entry.getValue());
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) check(target, entry.getValue());
        }
        for (var entry : new TreeMap<>(replaced).entrySet()) {
            Path relative = relative(entry.getKey());
            Path old = root.resolve(relative);
            Path backup = journal.resolve("originals").resolve(relative);
            if (old.startsWith(journal) || old.startsWith(payload) || payload.startsWith(old)) {
                throw new IllegalArgumentException("Replaced file paths overlap");
            }
            checkParents(root, old.getParent());
            checkParents(root, backup.getParent());
            boolean hasOld = Files.exists(old, LinkOption.NOFOLLOW_LINKS);
            boolean hasBackup = Files.exists(backup, LinkOption.NOFOLLOW_LINKS);
            if (hasOld) check(old, entry.getValue());
            if (hasBackup) check(backup, entry.getValue());
            if (!hasOld && !hasBackup) throw new IllegalStateException("Missing original file and backup: " + old);
        }
        Path marker = journal.resolve("applied");
        String identity = identity(additions, replaced);
        Path started = journal.resolve("started");
        if (!Files.exists(started, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(journal, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isDirectory(journal, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalStateException("Invalid seasonal file journal");
                }
                try (var entries = Files.list(journal)) {
                    for (Path entry : entries.toList()) {
                        if (!entry.getFileName().toString().equals("started.tmp")
                                || !Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                            throw new IllegalStateException("Unexpected seasonal file journal entry");
                        }
                    }
                }
            }
            for (String name : additions.keySet()) rejectTemporary(root.resolve(relative(name)));
            for (String name : replaced.keySet()) {
                rejectTemporary(journal.resolve("originals").resolve(relative(name)));
            }
            checkParents(root, journal.getParent());
        } else if (!Files.isRegularFile(started, LinkOption.NOFOLLOW_LINKS)
                || !Files.readString(started, StandardCharsets.US_ASCII).equals(identity)) {
            throw new IllegalStateException("Seasonal file manifest changed");
        }
        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)
                    || !Files.readString(marker, StandardCharsets.US_ASCII).equals(identity)) {
                throw new IllegalStateException("Invalid seasonal file marker");
            }
            for (String name : additions.keySet()) check(root.resolve(relative(name)), additions.get(name));
            for (String name : replaced.keySet()) {
                if (Files.exists(root.resolve(relative(name)), LinkOption.NOFOLLOW_LINKS)) {
                    throw new IllegalStateException("Replaced file returned: " + name);
                }
                check(journal.resolve("originals").resolve(relative(name)), replaced.get(name));
            }
        }
    }

    private static void writeMarker(Path target, String value) throws Exception {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        if (Files.exists(temp, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(temp, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Invalid seasonal file temporary marker");
            }
            Files.delete(temp);
        }
        try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer data = ByteBuffer.wrap(bytes);
            while (data.hasRemaining()) channel.write(data);
            channel.force(true);
        }
        Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
    }

    private static void rejectTemporary(Path target) {
        Path temp = target.resolveSibling(target.getFileName() + ".christmas.tmp");
        if (Files.exists(temp, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Unexpected seasonal file temporary: " + temp);
        }
    }

    static void check(Path file, String expected) throws Exception {
        if (expected == null || !expected.matches("[0-9a-f]{64}")
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing file or invalid SHA-256: " + file);
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(file)) {
            byte[] buffer = new byte[65536];
            for (int n; (n = input.read(buffer)) != -1;) digest.update(buffer, 0, n);
        }
        if (!HexFormat.of().formatHex(digest.digest()).equals(expected)) {
            throw new IllegalStateException("Unexpected SHA-256: " + file);
        }
    }

    static Path relative(String name) {
        if (name == null || name.isEmpty() || name.contains("\\") || name.contains(":")
                || name.contains("\r") || name.contains("\n") || name.startsWith("/")
                || name.endsWith("/") || name.contains("//")) {
            throw new IllegalArgumentException("Invalid seasonal file path: " + name);
        }
        Path path = Path.of(name);
        if (path.isAbsolute()) throw new IllegalArgumentException("Absolute seasonal file path");
        for (Path part : path) {
            if (part.toString().equals(".") || part.toString().equals("..")) {
                throw new IllegalArgumentException("Invalid seasonal file path: " + name);
            }
        }
        return path;
    }

    private static String identity(Map<String, String> additions, Map<String, String> replaced) {
        StringBuilder text = new StringBuilder(APPLIED);
        new TreeMap<>(additions).forEach((name, hash) -> text.append("+ ").append(name).append(' ').append(hash).append('\n'));
        new TreeMap<>(replaced).forEach((name, hash) -> text.append("- ").append(name).append(' ').append(hash).append('\n'));
        return text.toString();
    }

    static void checkParents(Path root, Path directory) throws Exception {
        if (!directory.startsWith(root) || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Invalid seasonal file root: " + root);
        }
        Path current = root;
        for (Path part : root.relativize(directory)) {
            current = current.resolve(part);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Invalid seasonal file directory: " + current);
            }
        }
    }

    private static void copy(Path source, Path target, String expected, Path root) throws Exception {
        checkParents(root, target.getParent());
        Files.createDirectories(target.getParent());
        checkParents(root, target.getParent());
        Path temp = target.resolveSibling(target.getFileName() + ".christmas.tmp");
        if (Files.exists(temp, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(temp, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Invalid seasonal file temporary: " + temp);
            }
            Files.delete(temp);
        }
        Files.copy(source, temp);
        check(temp, expected);
        try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
        Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        check(target, expected);
    }
}
