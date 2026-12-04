import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

final class HubAtomicFileUpdate {
    private static final String APPLIED = "File update complete.\n";
    private static final long MAX_BYTES = 16L * 1024 * 1024;

    // The caller must hold the server world lock for the entire transaction.
    static void update(Path target, Path journal, Transform transform) throws Exception {
        target = target.toAbsolutePath().normalize();
        journal = journal.toAbsolutePath().normalize();
        if (target.startsWith(journal) || journal.startsWith(target)) {
            throw new IllegalArgumentException("File update paths overlap");
        }
        Files.createDirectories(journal);
        Path old = journal.resolve("original");
        Path next = journal.resolve("updated");
        Path marker = journal.resolve("applied");
        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) {
            byte[] original = read(old);
            byte[] updated = read(next);
            String expected = APPLIED + hash(original) + "\n" + hash(updated) + "\n";
            if (!Arrays.equals(read(marker), expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII))
                    || !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Invalid completed file update: " + target);
            }
            return;
        }
        if (!Files.exists(old, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.exists(next, LinkOption.NOFOLLOW_LINKS)) throw new IllegalStateException("Unexpected update file");
            byte[] original = read(target);
            transform.apply(original.clone());
            write(old, original, false);
        }
        byte[] original = read(old);
        byte[] updated = transform.apply(original.clone());
        if (!Files.exists(next, LinkOption.NOFOLLOW_LINKS)) {
            if (!Arrays.equals(read(target), original)) throw new IllegalStateException("File changed before preparation");
            write(next, updated, false);
        }
        if (!Arrays.equals(read(next), updated)) throw new IllegalStateException("Prepared file update changed");
        byte[] current = read(target);
        if (Arrays.equals(current, original)) {
            write(target, updated, true);
        } else if (!Arrays.equals(current, updated)) {
            throw new IllegalStateException("File changed during update: " + target);
        }
        if (!Arrays.equals(read(target), updated)) throw new IllegalStateException("File update verification failed");
        String completed = APPLIED + hash(original) + "\n" + hash(updated) + "\n";
        write(marker, completed.getBytes(java.nio.charset.StandardCharsets.US_ASCII), false);
    }

    static byte[] verifiedOriginal(Path journal) throws Exception {
        journal = journal.toAbsolutePath().normalize();
        byte[] original = read(journal.resolve("original"));
        byte[] updated = read(journal.resolve("updated"));
        String expected = APPLIED + hash(original) + "\n" + hash(updated) + "\n";
        if (!Arrays.equals(read(journal.resolve("applied")),
                expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
            throw new IllegalStateException("File update is not complete or its journal is invalid");
        }
        return original;
    }

    private static String hash(byte[] bytes) throws Exception {
        return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static byte[] read(Path path) throws Exception {
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > MAX_BYTES) {
            throw new IllegalStateException("Missing, invalid or oversized file: " + path);
        }
        return Files.readAllBytes(path);
    }

    private static void write(Path target, byte[] bytes, boolean replace) throws Exception {
        if (bytes.length > MAX_BYTES) throw new IllegalStateException("Update is too large");
        Path temp = target.resolveSibling(target.getFileName() + ".holiday.tmp");
        if (Files.exists(temp, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isRegularFile(temp, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Invalid file update temporary file: " + temp);
            }
            Files.delete(temp);
        }
        if (!replace && Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("File update destination already exists: " + target);
        }
        try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer data = ByteBuffer.wrap(bytes);
            while (data.hasRemaining()) channel.write(data);
            channel.force(true);
        }
        if (replace) Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        else Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
    }

    interface Transform {
        byte[] apply(byte[] original) throws Exception;
    }
}
