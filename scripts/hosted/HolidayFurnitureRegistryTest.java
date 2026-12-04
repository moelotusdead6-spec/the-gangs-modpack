import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class HolidayFurnitureRegistryTest {
    private static final String OLD = "a".repeat(64);
    private static final String NEW = "b".repeat(64);

    public static void main(String[] args) throws Exception {
        byte[] source = fixture(OLD, 0);
        byte[] merged = HolidayFurnitureRegistry.merge(source, Map.of(NEW, 121));
        require(Arrays.equals(merged, HolidayFurnitureRegistry.merge(source, Map.of(NEW, 121))),
            "Merge output is not deterministic");
        require(Arrays.equals(inflate(merged), inflate(fixture(Map.of(OLD, 0, NEW, 121)))),
            "Merge changed unrelated NBT or produced wrong mapping");
        require(Arrays.equals(inflate(merged),
                inflate(HolidayFurnitureRegistry.merge(merged, Map.of(NEW, 121)))),
            "Merge is not idempotent");
        expectFailure(() -> HolidayFurnitureRegistry.merge(source, Map.of(NEW, 0)));
        expectFailure(() -> HolidayFurnitureRegistry.merge(source, Map.of(OLD, 121)));
        expectFailure(() -> HolidayFurnitureRegistry.merge(source, Map.of(OLD, 121, NEW, 121)));
        HolidayFurnitureRegistry.requireMappings(source, Map.of(OLD, 0));
        expectFailure(() -> HolidayFurnitureRegistry.requireMappings(source, Map.of(OLD, 1)));
        expectFailure(() -> HolidayFurnitureRegistry.merge(new byte[] {1, 2, 3}, Map.of(NEW, 121)));
        if (args.length == 1) {
            byte[] real = Files.readAllBytes(Path.of(args[0]));
            byte[] withNew = HolidayFurnitureRegistry.merge(real, Map.of(NEW, 121));
            require(Arrays.equals(inflate(withNew),
                    inflate(HolidayFurnitureRegistry.merge(withNew, Map.of(NEW, 121)))),
                "Real-world registry merge is not idempotent");
        }
        if (args.length == 4) {
            byte[] sourceRegistry = Files.readAllBytes(Path.of(args[0]));
            byte[] hostRegistry = Files.readAllBytes(Path.of(args[1]));
            var additions = new java.util.TreeMap<String, Integer>();
            for (String line : Files.readAllLines(Path.of(args[2]), java.nio.charset.StandardCharsets.US_ASCII)) {
                if (line.isBlank()) continue;
                String[] parts = line.split("=", -1);
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Invalid furniture addition: " + line);
                }
                int target = Integer.parseInt(parts[1]);
                if (target < 121 || target > 127 || additions.put(parts[0], target) != null) {
                    throw new IllegalArgumentException("Invalid furniture addition: " + line);
                }
            }
            HolidayFurnitureRegistry.requireMappings(sourceRegistry, additions);
            byte[] holidayMerged = HolidayFurnitureRegistry.merge(hostRegistry, additions);
            require(Arrays.equals(inflate(holidayMerged),
                inflate(HolidayFurnitureRegistry.merge(holidayMerged, additions))),
                "Holiday model merge is not idempotent");
            Files.write(Path.of(args[3]), holidayMerged, java.nio.file.StandardOpenOption.CREATE_NEW);
        }
        System.out.println("PASS: furniture registry preserves unrelated NBT, merges safely, and rejects conflicts.");
    }

    private static byte[] fixture(String hash, int id) throws Exception {
        return fixture(Map.of(hash, id));
    }

    static byte[] fixture(Map<String, Integer> mappings) throws Exception {
        var raw = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(raw)) {
            out.writeByte(10);
            out.writeUTF("");
            out.writeByte(10);
            out.writeUTF("data");
            out.writeByte(10);
            out.writeUTF("usageCount");
            out.writeByte(3);
            out.writeUTF(OLD);
            out.writeInt(7);
            out.writeByte(0);
            out.writeByte(10);
            out.writeUTF("hashToIdentifier");
            for (var entry : new java.util.TreeMap<>(mappings).entrySet()) {
                out.writeByte(3);
                out.writeUTF(entry.getKey());
                out.writeInt(entry.getValue());
            }
            out.writeByte(0);
            out.writeByte(8);
            out.writeUTF("unrelated");
            out.writeUTF("preserve this");
            out.writeByte(0);
            out.writeByte(3);
            out.writeUTF("DataVersion");
            out.writeInt(3465);
            out.writeByte(0);
        }
        var compressed = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(compressed)) {
            gzip.write(raw.toByteArray());
        }
        return compressed.toByteArray();
    }

    private static byte[] inflate(byte[] input) throws Exception {
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(input))) {
            return gzip.readAllBytes();
        }
    }

    private static void expectFailure(Throwing action) throws Exception {
        try {
            action.run();
        } catch (IllegalArgumentException | IllegalStateException expected) {
            return;
        } catch (java.io.IOException expected) {
            return;
        }
        throw new AssertionError("Expected invalid registry to be rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private interface Throwing {
        void run() throws Exception;
    }
}
