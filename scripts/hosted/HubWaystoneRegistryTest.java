import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class HubWaystoneRegistryTest {
    private static final String HUB = "gangs:hub";
    private static final String RSW = "multiworld:rsw";

    public static void main(String[] args) throws Exception {
        Waystone oldOne = new Waystone(HUB, 1, "old-one");
        Waystone oldTwo = new Waystone(HUB, 2, "old-two");
        Waystone outside = new Waystone(RSW, 3, "outside");
        Waystone holiday = new Waystone(HUB, 4, "holiday");

        byte[] current = fixture(List.of(oldOne, oldTwo, outside), "preserve");
        byte[] candidate = fixture(List.of(holiday, new Waystone("minecraft:overworld", 5, "ignored")),
            "candidate");
        byte[] installed = HubWaystoneRegistry.replaceWorldRecords(current, candidate, HUB);
        require(Arrays.equals(inflate(installed), inflate(fixture(List.of(outside, holiday), "preserve"))),
            "Replacing hub records changed unrelated NBT or non-hub waystones");
        require(Arrays.equals(inflate(installed),
                inflate(HubWaystoneRegistry.replaceWorldRecords(installed, candidate, HUB))),
            "Replacing the same hub records is not idempotent");

        byte[] restored = HubWaystoneRegistry.replaceWorldRecords(installed,
            fixture(List.of(oldOne, oldTwo), "old"), HUB);
        require(Arrays.equals(inflate(restored), inflate(fixture(List.of(outside, oldOne, oldTwo), "preserve"))),
            "Restoration failed to preserve non-hub waystones and restore originals");
        expectFailure(() -> HubWaystoneRegistry.replaceWorldRecords(
            fixture(List.of(outside, new Waystone("minecraft:overworld", 4, "collision")), "current"),
            candidate, HUB));
        expectFailure(() -> HubWaystoneRegistry.replaceWorldRecords(
            fixture(List.of(outside, outside), "duplicate"), candidate, HUB));
        expectFailure(() -> HubWaystoneRegistry.replaceWorldRecords(current, candidate, "bad world"));
        expectFailure(() -> HubWaystoneRegistry.replaceWorldRecords(new byte[] {1, 2, 3}, candidate, HUB));

        if (args.length == 1) {
            byte[] localRegistry = Files.readAllBytes(Path.of(args[0]));
            List<String> localHubUuids = HubWaystoneRegistry.worldUuids(localRegistry, HUB);
            require(localHubUuids.size() == 1, "Expected one registered Christmas hub waystone");
            byte[] imported = HubWaystoneRegistry.replaceWorldRecords(current, localRegistry, HUB);
            require(HubWaystoneRegistry.worldUuids(imported, HUB).equals(localHubUuids),
                "Local Christmas hub waystone identity was not imported");
        }
        System.out.println("PASS: hub waystones replace and restore without losing unrelated entries.");
    }

    static byte[] fixture(List<Waystone> waystones, String unrelated) throws Exception {
        var raw = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(raw)) {
            out.writeByte(10);
            out.writeUTF("");
            out.writeByte(10);
            out.writeUTF("data");
            out.writeByte(9);
            out.writeUTF("Waystones");
            out.writeByte(10);
            out.writeInt(waystones.size());
            for (Waystone waystone : waystones) {
                stringTag(out, "Type", "waystones:waystone");
                stringTag(out, "World", waystone.world);
                out.writeByte(11);
                out.writeUTF("WaystoneUid");
                out.writeInt(4);
                out.writeInt(waystone.uid);
                out.writeInt(0);
                out.writeInt(0);
                out.writeInt(0);
                stringTag(out, "Name", waystone.name);
                out.writeByte(0);
            }
            stringTag(out, "Unrelated", unrelated);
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

    private static void stringTag(DataOutputStream out, String key, String value) throws Exception {
        out.writeByte(8);
        out.writeUTF(key);
        out.writeUTF(value);
    }

    private static byte[] inflate(byte[] compressed) throws Exception {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            return gzip.readAllBytes();
        }
    }

    private static void expectFailure(Throwing action) throws Exception {
        try {
            action.run();
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Expected invalid waystone registry to be rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    record Waystone(String world, int uid, String name) {}

    private interface Throwing {
        void run() throws Exception;
    }
}
