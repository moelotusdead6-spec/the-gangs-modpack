import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

final class HolidayFurnitureRegistry {
    private static final int MAX_NBT_BYTES = 16 * 1024 * 1024;

    static void requireMappings(byte[] compressed, Map<String, Integer> expectedMappings) throws Exception {
        byte[] raw;
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            raw = gzip.readNBytes(MAX_NBT_BYTES + 1);
        }
        if (raw.length > MAX_NBT_BYTES) throw new IllegalArgumentException("Furniture registry is too large");
        var reader = new Reader(raw);
        if (reader.byteValue() != 10) throw new IllegalArgumentException("Invalid NBT root");
        reader.string();
        Node root = reader.node(10, 0);
        if (reader.position != raw.length) throw new IllegalArgumentException("Trailing NBT data");
        Node mappings = child(child(root, "data", 10), "hashToIdentifier", 10);
        for (var entry : expectedMappings.entrySet()) {
            Node current = mappings.children.get(entry.getKey());
            if (current == null || current.type != 3 || current.intValue != entry.getValue()) {
                throw new IllegalStateException("Unexpected furniture identifier mapping: " + entry.getKey());
            }
        }
    }

    static byte[] merge(byte[] compressed, Map<String, Integer> additions) throws Exception {
        Set<Integer> ids = new java.util.HashSet<>();
        for (var entry : additions.entrySet()) {
            if (!entry.getKey().matches("[0-9a-f]{64}") || entry.getValue() < 0 || entry.getValue() > 127
                    || !ids.add(entry.getValue())) {
                throw new IllegalArgumentException("Invalid furniture mapping");
            }
        }

        byte[] raw;
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            raw = gzip.readNBytes(MAX_NBT_BYTES + 1);
        }
        if (raw.length > MAX_NBT_BYTES) throw new IllegalArgumentException("Furniture registry is too large");
        var reader = new Reader(raw);
        if (reader.byteValue() != 10) throw new IllegalArgumentException("Invalid NBT root");
        reader.string();
        Node root = reader.node(10, 0);
        if (reader.position != raw.length) throw new IllegalArgumentException("Trailing NBT data");
        Node data = child(root, "data", 10);
        Node mappings = child(data, "hashToIdentifier", 10);
        child(data, "usageCount", 10);

        Map<Integer, String> existingIds = new HashMap<>();
        for (var entry : mappings.children.entrySet()) {
            if (!entry.getKey().matches("[0-9a-f]{64}") || entry.getValue().type != 3) {
                throw new IllegalArgumentException("Invalid existing furniture mapping");
            }
            String previous = existingIds.put(entry.getValue().intValue, entry.getKey());
            if (previous != null) throw new IllegalArgumentException("Duplicate existing furniture identifier");
        }
        var output = new ByteArrayOutputStream();
        output.write(raw, 0, mappings.end - 1);
        try (var entries = new DataOutputStream(output)) {
            for (var entry : new java.util.TreeMap<>(additions).entrySet()) {
                Node current = mappings.children.get(entry.getKey());
                if (current != null) {
                    if (current.intValue != entry.getValue()) {
                        throw new IllegalStateException("Furniture model already has a different identifier");
                    }
                    continue;
                }
                if (existingIds.containsKey(entry.getValue())) {
                    throw new IllegalStateException("Furniture identifier is already in use: " + entry.getValue());
                }
                entries.writeByte(3);
                entries.writeUTF(entry.getKey());
                entries.writeInt(entry.getValue());
            }
            entries.write(raw, mappings.end - 1, raw.length - mappings.end + 1);
        }
        var result = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(result)) {
            gzip.write(output.toByteArray());
        }
        return result.toByteArray();
    }

    private static Node child(Node parent, String name, int type) {
        Node result = parent.children.get(name);
        if (result == null || result.type != type) {
            throw new IllegalArgumentException("Missing or invalid furniture registry field: " + name);
        }
        return result;
    }

    private static final class Node {
        final int type;
        final Map<String, Node> children = new HashMap<>();
        int intValue;
        int end;

        Node(int type) {
            this.type = type;
        }
    }

    private static final class Reader {
        final byte[] bytes;
        int position;

        Reader(byte[] bytes) {
            this.bytes = bytes;
        }

        int byteValue() {
            require(1);
            return bytes[position++] & 255;
        }

        int integer() {
            require(4);
            int value = ((bytes[position] & 255) << 24) | ((bytes[position + 1] & 255) << 16)
                | ((bytes[position + 2] & 255) << 8) | (bytes[position + 3] & 255);
            position += 4;
            return value;
        }

        String string() {
            int length = (byteValue() << 8) | byteValue();
            require(length);
            String value = new String(bytes, position, length, StandardCharsets.UTF_8);
            position += length;
            return value;
        }

        Node node(int type, int depth) {
            if (depth > 64) throw new IllegalArgumentException("NBT nesting too deep");
            Node result = new Node(type);
            switch (type) {
                case 1 -> skip(1);
                case 2 -> skip(2);
                case 3 -> result.intValue = integer();
                case 4, 6 -> skip(8);
                case 5 -> skip(4);
                case 7, 11, 12 -> {
                    int count = integer();
                    int width = type == 7 ? 1 : type == 11 ? 4 : 8;
                    if (count < 0 || count > (bytes.length - position) / width) {
                        throw new IllegalArgumentException("Invalid NBT array");
                    }
                    skip(count * width);
                }
                case 8 -> string();
                case 9 -> {
                    int elementType = byteValue();
                    int count = integer();
                    if (count < 0 || count > bytes.length - position || (elementType == 0 && count != 0)) {
                        throw new IllegalArgumentException("Invalid NBT list");
                    }
                    for (int i = 0; i < count; i++) node(elementType, depth + 1);
                }
                case 10 -> {
                    for (;;) {
                        int childType = byteValue();
                        if (childType == 0) break;
                        String name = string();
                        if (result.children.put(name, node(childType, depth + 1)) != null) {
                            throw new IllegalArgumentException("Duplicate NBT field: " + name);
                        }
                    }
                }
                default -> throw new IllegalArgumentException("Invalid NBT type: " + type);
            }
            result.end = position;
            return result;
        }

        void skip(int count) {
            require(count);
            position += count;
        }

        void require(int count) {
            if (count < 0 || count > bytes.length - position) {
                throw new IllegalArgumentException("Truncated NBT");
            }
        }
    }
}
