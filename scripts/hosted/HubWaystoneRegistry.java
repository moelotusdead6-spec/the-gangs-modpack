import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

final class HubWaystoneRegistry {
    private static final int MAX_NBT_BYTES = 16 * 1024 * 1024;
    private static final int MAX_WAYSTONES = 100_000;

    static byte[] replaceWorldRecords(byte[] currentCompressed, byte[] replacementCompressed, String world)
            throws Exception {
        if (world == null || !world.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
            throw new IllegalArgumentException("Invalid waystone world identifier");
        }
        Document current = Document.read(currentCompressed);
        Document replacement = Document.read(replacementCompressed);
        Tag currentList = waystoneList(current.root);
        Tag replacementList = waystoneList(replacement.root);

        List<Tag> retained = new ArrayList<>();
        Set<String> identifiers = new HashSet<>();
        for (Tag entry : currentList.elements) {
            if (world.equals(stringField(entry, "World"))) continue;
            String id = uuid(entry);
            if (!identifiers.add(id)) throw new IllegalStateException("Duplicate saved waystone UUID: " + id);
            retained.add(entry);
        }

        List<Tag> additions = new ArrayList<>();
        for (Tag entry : replacementList.elements) {
            if (!world.equals(stringField(entry, "World"))) continue;
            String id = uuid(entry);
            if (!identifiers.add(id)) throw new IllegalStateException("Waystone UUID is already registered: " + id);
            additions.add(entry);
        }
        if (retained.size() + additions.size() > MAX_WAYSTONES) {
            throw new IllegalArgumentException("Too many saved waystones");
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream(current.raw.length
                + additions.stream().mapToInt(entry -> entry.end - entry.start).sum());
        output.write(current.raw, 0, currentList.countOffset);
        try (DataOutputStream out = new DataOutputStream(output)) {
            out.writeInt(retained.size() + additions.size());
            for (Tag entry : retained) output.write(current.raw, entry.start, entry.end - entry.start);
            for (Tag entry : additions) {
                output.write(replacement.raw, entry.start, entry.end - entry.start);
            }
        }
        output.write(current.raw, currentList.end, current.raw.length - currentList.end);

        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(compressed)) {
            gzip.write(output.toByteArray());
        }
        return compressed.toByteArray();
    }

    static List<String> worldUuids(byte[] registryCompressed, String world) throws Exception {
        Document document = Document.read(registryCompressed);
        List<String> result = new ArrayList<>();
        for (Tag entry : waystoneList(document.root).elements) {
            if (world.equals(stringField(entry, "World"))) result.add(uuid(entry));
        }
        return List.copyOf(result);
    }

    private static Tag waystoneList(Tag root) {
        Tag data = root.children.get("data");
        if (data == null || data.type != 10) throw new IllegalArgumentException("Missing waystone data compound");
        Tag list = data.children.get("Waystones");
        if (list == null || list.type != 9 || list.elementType != 10) {
            throw new IllegalArgumentException("Missing or invalid Waystones list");
        }
        return list;
    }

    private static String stringField(Tag compound, String name) {
        Tag field = compound.children.get(name);
        if (field == null || field.type != 8 || field.stringValue == null) {
            throw new IllegalArgumentException("Missing or invalid waystone field: " + name);
        }
        return field.stringValue;
    }

    private static String uuid(Tag compound) {
        Tag field = compound.children.get("WaystoneUid");
        if (field == null || field.type != 11 || field.intArray == null || field.intArray.length != 4) {
            throw new IllegalArgumentException("Missing or invalid waystone UUID");
        }
        return java.util.Arrays.toString(field.intArray);
    }

    private static final class Document {
        final byte[] raw;
        final Tag root;

        private Document(byte[] raw, Tag root) {
            this.raw = raw;
            this.root = root;
        }

        static Document read(byte[] compressed) throws Exception {
            if (compressed == null || compressed.length > MAX_NBT_BYTES) {
                throw new IllegalArgumentException("Waystone registry is too large");
            }
            byte[] raw;
            try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
                raw = gzip.readNBytes(MAX_NBT_BYTES + 1);
            }
            if (raw.length > MAX_NBT_BYTES) throw new IllegalArgumentException("Waystone registry is too large");
            Reader reader = new Reader(raw);
            Tag root = reader.namedTag(0);
            if (root.type != 10 || reader.position != raw.length) {
                throw new IllegalArgumentException("Invalid waystone registry NBT");
            }
            return new Document(raw, root);
        }
    }

    private static final class Tag {
        final int type;
        final String name;
        final int start;
        int end;
        String stringValue;
        int[] intArray;
        int elementType;
        int countOffset;
        List<Tag> elements;
        Map<String, Tag> children;

        Tag(int type, String name, int start) {
            this.type = type;
            this.name = name;
            this.start = start;
        }
    }

    private static final class Reader {
        final byte[] bytes;
        int position;

        Reader(byte[] bytes) {
            this.bytes = bytes;
        }

        Tag namedTag(int depth) {
            int start = position;
            int type = unsignedByte();
            if (type == 0) throw new IllegalArgumentException("Unexpected end tag");
            String name = string();
            return payload(type, name, start, depth);
        }

        Tag payload(int type, String name, int start, int depth) {
            if (depth > 64) throw new IllegalArgumentException("Waystone NBT is nested too deeply");
            Tag tag = new Tag(type, name, start);
            switch (type) {
                case 1 -> skip(1);
                case 2 -> skip(2);
                case 3 -> skip(4);
                case 4, 6 -> skip(8);
                case 5 -> skip(4);
                case 7, 11, 12 -> {
                    int count = integer();
                    int width = type == 7 ? 1 : type == 11 ? 4 : 8;
                    if (count < 0 || count > (bytes.length - position) / width) {
                        throw new IllegalArgumentException("Invalid waystone NBT array");
                    }
                    if (type == 11) {
                        tag.intArray = new int[count];
                        for (int i = 0; i < count; i++) tag.intArray[i] = integer();
                    } else {
                        skip(count * width);
                    }
                }
                case 8 -> tag.stringValue = string();
                case 9 -> {
                    tag.elementType = unsignedByte();
                    int count = integer();
                    tag.countOffset = position - 4;
                    if (count < 0 || count > MAX_WAYSTONES || (tag.elementType == 0 && count != 0)) {
                        throw new IllegalArgumentException("Invalid waystone NBT list");
                    }
                    tag.elements = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        int entryStart = position;
                        Tag entry = payload(tag.elementType, null, entryStart, depth + 1);
                        tag.elements.add(entry);
                    }
                }
                case 10 -> {
                    tag.children = new LinkedHashMap<>();
                    for (;;) {
                        int childStart = position;
                        int childType = unsignedByte();
                        if (childType == 0) break;
                        String childName = string();
                        Tag child = payload(childType, childName, childStart, depth + 1);
                        if (tag.children.put(childName, child) != null) {
                            throw new IllegalArgumentException("Duplicate waystone NBT field: " + childName);
                        }
                    }
                }
                default -> throw new IllegalArgumentException("Invalid waystone NBT tag: " + type);
            }
            tag.end = position;
            return tag;
        }

        int unsignedByte() {
            require(1);
            return bytes[position++] & 255;
        }

        int integer() {
            require(4);
            int value = ByteBuffer.wrap(bytes, position, 4).getInt();
            position += 4;
            return value;
        }

        String string() {
            int length = (unsignedByte() << 8) | unsignedByte();
            require(length);
            String value = new String(bytes, position, length, StandardCharsets.UTF_8);
            position += length;
            return value;
        }

        void skip(int count) {
            require(count);
            position += count;
        }

        void require(int count) {
            if (count < 0 || count > bytes.length - position) {
                throw new IllegalArgumentException("Truncated waystone NBT");
            }
        }
    }
}
