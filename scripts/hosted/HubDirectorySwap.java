import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;

final class HubDirectorySwap {
    private static final String APPLIED = "Hub directory swap complete.\n";

    // The caller must hold the server world lock for the entire transaction.
    static void swap(Path current, Path staged, Path backup, Path journal, String expectedCandidate) throws Exception {
        requireHash(expectedCandidate);
        current = current.toAbsolutePath().normalize();
        staged = staged.toAbsolutePath().normalize();
        backup = backup.toAbsolutePath().normalize();
        journal = journal.toAbsolutePath().normalize();
        if (current.startsWith(staged) || staged.startsWith(current) || current.startsWith(backup)
                || backup.startsWith(current) || staged.startsWith(backup) || backup.startsWith(staged)
                || journal.startsWith(current) || journal.startsWith(staged) || journal.startsWith(backup)) {
            throw new IllegalArgumentException("Hub swap paths overlap");
        }
        Path marker = journal.resolveSibling(journal.getFileName() + ".applied");
        if (!Files.exists(journal, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS) || Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Unexpected existing backup or marker");
            }
            String originalHash = treeHash(current);
            if (!treeHash(staged).equals(expectedCandidate)) throw new IllegalStateException("Staged hub changed");
            writeNew(journal, originalHash + "\n" + expectedCandidate + "\n");
        }
        if (!Files.isRegularFile(journal, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Invalid swap journal");
        }
        String[] record = Files.readString(journal, StandardCharsets.US_ASCII).split("\n", -1);
        if (record.length != 3 || !record[2].isEmpty()) throw new IllegalStateException("Invalid swap journal");
        requireHash(record[0]);
        if (!record[1].equals(expectedCandidate)) throw new IllegalStateException("Swap candidate changed");

        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)
                    || !Files.readString(marker, StandardCharsets.US_ASCII).equals(APPLIED)
                    || !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)
                    || Files.exists(staged, LinkOption.NOFOLLOW_LINKS)
                    || !treeHash(backup).equals(record[0])) {
                throw new IllegalStateException("Invalid completed hub swap");
            }
            return;
        }
        if (!Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
            if (!treeHash(current).equals(record[0]) || !treeHash(staged).equals(expectedCandidate)) {
                throw new IllegalStateException("Hub changed after swap preparation");
            }
            Files.move(current, backup, StandardCopyOption.ATOMIC_MOVE);
        }
        if (!treeHash(backup).equals(record[0])) throw new IllegalStateException("Original hub backup is invalid");
        boolean hasCurrent = Files.exists(current, LinkOption.NOFOLLOW_LINKS);
        boolean hasStage = Files.exists(staged, LinkOption.NOFOLLOW_LINKS);
        if (!hasCurrent && hasStage) {
            if (!treeHash(staged).equals(expectedCandidate)) throw new IllegalStateException("Staged hub changed");
            Files.move(staged, current, StandardCopyOption.ATOMIC_MOVE);
        } else if (!hasCurrent || hasStage) {
            throw new IllegalStateException("Unrecoverable hub swap state");
        }
        if (!treeHash(current).equals(expectedCandidate)) throw new IllegalStateException("Installed hub changed");
        writeNew(marker, APPLIED);
    }

    static String treeHash(Path directory) throws Exception {
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Missing hub directory: " + directory);
        }
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (var paths = Files.walk(directory)) {
            for (Path path : paths.sorted(java.util.Comparator.comparing(
                    p -> directory.relativize(p).toString().replace('\\', '/'))).toList()) {
                String name = directory.relativize(path).toString().replace('\\', '/');
                byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
                digest.update(ByteBuffer.allocate(4).putInt(nameBytes.length).array());
                digest.update(nameBytes);
                if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
                    digest.update((byte) 'D');
                } else if (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                    digest.update((byte) 'F');
                    digest.update(ByteBuffer.allocate(8).putLong(Files.size(path)).array());
                    try (InputStream input = Files.newInputStream(path)) {
                        byte[] buffer = new byte[65536];
                        for (int n; (n = input.read(buffer)) != -1;) digest.update(buffer, 0, n);
                    }
                } else {
                    throw new IllegalStateException("Unsupported hub file: " + path);
                }
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    static String verifiedBackupHash(Path backup, Path journal) throws Exception {
        Path marker = journal.resolveSibling(journal.getFileName() + ".applied");
        if (!Files.isRegularFile(journal, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)
                || !Files.readString(marker, StandardCharsets.US_ASCII).equals(APPLIED)) {
            throw new IllegalStateException("Hub swap is not complete");
        }
        String[] record = Files.readString(journal, StandardCharsets.US_ASCII).split("\n", -1);
        if (record.length != 3 || !record[2].isEmpty()) throw new IllegalStateException("Invalid swap journal");
        requireHash(record[0]);
        requireHash(record[1]);
        if (!treeHash(backup).equals(record[0])) throw new IllegalStateException("Original hub backup is invalid");
        return record[0];
    }

    private static void writeNew(Path target, String value) throws Exception {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        if (Files.exists(temp, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(temp, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Invalid swap journal temporary file");
            }
            Files.delete(temp);
        }
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Swap journal already exists");
        }
        try (var channel = java.nio.channels.FileChannel.open(temp, StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE)) {
            ByteBuffer data = ByteBuffer.wrap(bytes);
            while (data.hasRemaining()) channel.write(data);
            channel.force(true);
        }
        Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
    }

    private static void requireHash(String hash) {
        if (hash == null || !hash.matches("[0-9a-f]{64}")) throw new IllegalArgumentException("Invalid tree hash");
    }
}
