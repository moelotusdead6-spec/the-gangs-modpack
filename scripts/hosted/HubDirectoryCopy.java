import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;

final class HubDirectoryCopy {
    // The caller must hold the server world lock for the entire transaction.
    static void copy(Path source, Path destination, Path scratch, String expectedHash) throws Exception {
        source = source.toAbsolutePath().normalize();
        destination = destination.toAbsolutePath().normalize();
        scratch = scratch.toAbsolutePath().normalize();
        if (source.startsWith(destination) || destination.startsWith(source) || source.startsWith(scratch)
                || scratch.startsWith(source) || destination.startsWith(scratch) || scratch.startsWith(destination)) {
            throw new IllegalArgumentException("Hub copy paths overlap");
        }
        if (!HubDirectorySwap.treeHash(source).equals(expectedHash)) {
            throw new IllegalStateException("Hub copy source changed");
        }
        ensureDirectory(destination);
        ensureDirectory(scratch);
        try (var entries = Files.walk(source)) {
            for (Path entry : entries.sorted().toList()) {
                Path relative = source.relativize(entry);
                Path target = destination.resolve(relative);
                if (Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)) {
                    ensureDirectory(target);
                } else if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
                    if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                        if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS) || Files.mismatch(entry, target) != -1) {
                            throw new IllegalStateException("Conflicting staged hub file: " + target);
                        }
                        continue;
                    }
                    String name = relative.toString().replace('\\', '/');
                    String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(name.getBytes(StandardCharsets.UTF_8)));
                    Path temp = scratch.resolve(hash + ".tmp");
                    if (Files.exists(temp, LinkOption.NOFOLLOW_LINKS)) {
                        if (!Files.isRegularFile(temp, LinkOption.NOFOLLOW_LINKS)) {
                            throw new IllegalStateException("Invalid staged hub temporary file: " + temp);
                        }
                        Files.delete(temp);
                    }
                    Files.copy(entry, temp);
                    if (Files.mismatch(entry, temp) != -1) throw new IllegalStateException("Hub copy did not verify");
                    try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                        channel.force(true);
                    }
                    Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
                } else {
                    throw new IllegalStateException("Unsupported hub file: " + entry);
                }
            }
        }
        if (!HubDirectorySwap.treeHash(source).equals(expectedHash)
                || !HubDirectorySwap.treeHash(destination).equals(expectedHash)) {
            throw new IllegalStateException("Copied hub failed verification");
        }
    }

    private static void ensureDirectory(Path path) throws Exception {
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) Files.createDirectory(path);
        if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalStateException("Invalid hub copy directory: " + path);
        }
    }
}
