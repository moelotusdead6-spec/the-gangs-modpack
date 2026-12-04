public final class HubConfigUpdateTest {
    public static void main(String[] args) throws Exception {
        String old = "{\n  \"portalHubDimension\": \"gangs:hub\",\n  \"hubTeleportX\": 0,\n"
            + "  \"hubTeleportY\": 68,\n  \"hubTeleportZ\": 0,\n  \"hubTeleportYaw\": 0.0,\n"
            + "  \"hubTeleportPitch\": 0,\n  \"unrelated\": true\n}\n";
        String holiday = HubConfigUpdate.holiday(old);
        require(holiday.contains("\"hubTeleportY\": 61") && holiday.contains("\"hubTeleportZ\": -6"),
            "Incorrect holiday arrival");
        require(HubConfigUpdate.restore(holiday).equals(old), "Restoration changed unrelated config");
        String windows = old.replace("\n", "\r\n");
        require(HubConfigUpdate.restore(HubConfigUpdate.holiday(windows)).equals(windows),
            "Windows line endings were not preserved");
        String edited = holiday.replace("\"unrelated\": true", "\"unrelated\": false");
        require(HubConfigUpdate.restore(edited).contains("\"unrelated\": false"), "Lost a later config edit");
        expectFailure(() -> HubConfigUpdate.holiday(old.replace("\"hubTeleportY\": 68", "\"hubTeleportY\": 70")));
        expectFailure(() -> HubConfigUpdate.restore(holiday.replace("\"hubTeleportZ\": -6", "\"hubTeleportZ\": 1")));
        expectFailure(() -> HubConfigUpdate.holiday(old.replace("\"hubTeleportX\": 0,",
            "\"hubTeleportX\": 0,\n  \"hubTeleportX\": 0,")));
        if (args.length == 1) {
            String fixture = java.nio.file.Files.readString(java.nio.file.Path.of(args[0]));
            require(HubConfigUpdate.holiday(HubConfigUpdate.restore(fixture)).equals(fixture),
                "Fixture configuration did not survive a restoration round trip");
        }
        System.out.println("PASS: holiday and restored hub coordinates preserve unrelated settings and reject conflicts.");
    }

    private static void expectFailure(Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected configuration update to be rejected");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
