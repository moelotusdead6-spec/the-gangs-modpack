import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

public final class HubWaystoneUpdateTest {
    private static final String HUB = "gangs:hub";
    private static final String RSW = "multiworld:rsw";

    public static void main(String[] args) throws Exception {
        HubWaystoneRegistryTest.main(args);
        Path root = Files.createTempDirectory("hub-waystone-update-test-");
        try {
            Path registry = root.resolve("waystones.dat");
            Path installJournal = root.resolve("install");
            Path restoreJournal = root.resolve("restore");
            var oldHub = List.of(
                new HubWaystoneRegistryTest.Waystone(HUB, 1, "old-one"),
                new HubWaystoneRegistryTest.Waystone(HUB, 2, "old-two"));
            var original = HubWaystoneRegistryTest.fixture(List.of(
                oldHub.get(0),
                oldHub.get(1),
                new HubWaystoneRegistryTest.Waystone(RSW, 3, "rsw-existing")), "unrelated");
            var holiday = HubWaystoneRegistryTest.fixture(List.of(
                new HubWaystoneRegistryTest.Waystone(HUB, 4, "holiday")), "holiday");
            Files.write(registry, original);

            HubWaystoneUpdate.install(registry, installJournal, holiday);
            HubWaystoneUpdate.install(registry, installJournal, holiday);
            require(HubWaystoneRegistry.worldUuids(Files.readAllBytes(registry), HUB).size() == 1,
                "Holiday waystone was not installed exactly once");
            require(HubWaystoneRegistry.worldUuids(Files.readAllBytes(registry), RSW)
                    .equals(HubWaystoneRegistry.worldUuids(original, RSW)),
                "Installing the hub changed the RSW waystone");

            var seasonData = HubWaystoneRegistryTest.fixture(List.of(
                new HubWaystoneRegistryTest.Waystone(HUB, 4, "holiday"),
                new HubWaystoneRegistryTest.Waystone(RSW, 3, "rsw-existing"),
                new HubWaystoneRegistryTest.Waystone(RSW, 5, "rsw-season")), "season");
            Files.write(registry, HubWaystoneRegistry.replaceWorldRecords(
                Files.readAllBytes(registry), seasonData, RSW));
            HubWaystoneUpdate.install(registry, installJournal, holiday);
            require(HubWaystoneRegistry.worldUuids(Files.readAllBytes(registry), RSW).size() == 2,
                "Replaying the install discarded seasonal non-hub waystones");

            HubWaystoneUpdate.restore(registry, installJournal, restoreJournal);
            HubWaystoneUpdate.restore(registry, installJournal, restoreJournal);
            byte[] restored = Files.readAllBytes(registry);
            require(HubWaystoneRegistry.worldUuids(restored, HUB)
                    .equals(HubWaystoneRegistry.worldUuids(original, HUB)),
                "Restore did not reinstate the original hub waystones");
            require(HubWaystoneRegistry.worldUuids(restored, RSW).size() == 2,
                "Restore discarded waystones added outside the hub during the season");
            require(HubAtomicFileUpdate.verifiedOriginal(installJournal).length == original.length,
                "Original registry backup was not verified");
            HubAtomicFileUpdateTest.main(new String[] {root.resolve("atomic-tests").toString()});

            Path invalid = root.resolve("invalid");
            Files.createDirectories(invalid);
            Files.writeString(invalid.resolve("original"), "bad");
            expectFailure(() -> HubWaystoneUpdate.restore(registry, invalid, root.resolve("invalid-restore")));
            System.out.println("PASS: waystone install/replay/restore preserves hub identity and seasonal non-hub entries.");
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static void expectFailure(Action action) throws Exception {
        try {
            action.run();
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Expected invalid waystone journal to be rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private interface Action {
        void run() throws Exception;
    }
}
