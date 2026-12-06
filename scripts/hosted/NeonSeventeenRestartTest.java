import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

public final class NeonSeventeenRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("world"));
        Files.createFile(root.resolve(Path.of("world", "session.lock")));
        Files.createDirectories(root.resolve("mods"));
        Files.createDirectories(root.resolve(NeonSeventeenRestart.PAYLOAD.getParent()));
        Files.createDirectories(root.resolve(NeonSeventeenRestart.GUI_PAYLOAD.getParent()));
        Files.createDirectories(root.resolve(NeonSeventeenRestart.OVERRIDES.getParent()));
        Files.copy(Path.of(args[1]), root.resolve(NeonSeventeenRestart.MOD));
        Files.copy(Path.of(args[2]), root.resolve(NeonSeventeenRestart.PAYLOAD));
        Files.copy(Path.of(args[3]), root.resolve(NeonSeventeenRestart.GUI));
        Files.copy(Path.of(args[4]), root.resolve(NeonSeventeenRestart.GUI_PAYLOAD));
        Set<String> added = models(Path.of(args[2]));
        Set<String> old = models(Path.of(args[1]));
        require(added.containsAll(old), "Existing sign models must be retained");
        added.removeAll(old);
        require(added.equals(Set.copyOf(NeonSeventeenRestart.DENY)), "New signs must exactly match exclusions");
        String original = "{\n  \"denyItems\": {\n    \"minecraft:stone\": true\n  },\n  \"other\": 123\n}\n";
        Files.writeString(root.resolve(NeonSeventeenRestart.OVERRIDES), original);
        try (var channel = FileChannel.open(root.resolve(Path.of("world", "session.lock")), StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            expectFailure(() -> NeonSeventeenRestart.install(root));
        }
        HubSeasonFiles.check(root.resolve(NeonSeventeenRestart.MOD), NeonSeventeenRestart.OLD_HASH);
        Path duplicate = root.resolve(Path.of("mods", "unexpected.jar"));
        try (var jar = new JarOutputStream(Files.newOutputStream(duplicate))) {
            jar.putNextEntry(new JarEntry("fabric.mod.json"));
            jar.write("{\"id\":\"neon-wall-wonders-gwbzt3mk\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            jar.closeEntry();
        }
        expectFailure(() -> NeonSeventeenRestart.install(root));
        require(Files.readString(root.resolve(NeonSeventeenRestart.OVERRIDES)).equals(original), "Duplicate changed overrides");
        Files.delete(duplicate);
        NeonSeventeenRestart.install(root);
        HubSeasonFiles.check(root.resolve(NeonSeventeenRestart.MOD), NeonSeventeenRestart.NEW_HASH);
        HubSeasonFiles.check(root.resolve(NeonSeventeenRestart.GUI), NeonSeventeenRestart.NEW_GUI_HASH);
        HubSeasonFiles.check(root.resolve(NeonSeventeenRestart.JOURNAL).resolve("shop-gui").resolve("original"),
            NeonSeventeenRestart.OLD_GUI_HASH);
        String updated = Files.readString(root.resolve(NeonSeventeenRestart.OVERRIDES));
        require(updated.equals(ClaimTrustRestart.addDenyEntries(original, NeonSeventeenRestart.DENY)), "Only deny entries should change");
        require(NeonSeventeenRestart.DENY.size() == 11, "All 11 new signs excluded");
        require(Files.readString(root.resolve(NeonSeventeenRestart.JOURNAL).resolve("overrides").resolve("original")).equals(original), "Overrides backup");
        NeonSeventeenRestart.install(root);
        require(Files.readString(root.resolve(NeonSeventeenRestart.OVERRIDES)).equals(updated), "Replay changed overrides");
        Files.writeString(root.resolve(NeonSeventeenRestart.MOD), "conflict");
        expectFailure(() -> NeonSeventeenRestart.install(root));
        require(Files.readString(root.resolve(NeonSeventeenRestart.MOD)).equals("conflict"), "Conflict overwritten");
        expectFailure(() -> NeonSeventeenRestart.mergeOverrides(
            "{\"denyItems\":{\"" + NeonSeventeenRestart.DENY.get(0) + "\":false}}"));
        Path interrupted = root.resolve("interrupted");
        Files.createDirectories(interrupted.resolve("world"));
        Files.createFile(interrupted.resolve(Path.of("world", "session.lock")));
        Files.createDirectories(interrupted.resolve("mods"));
        Files.createDirectories(interrupted.resolve(NeonSeventeenRestart.PAYLOAD.getParent()));
        Files.createDirectories(interrupted.resolve(NeonSeventeenRestart.GUI_PAYLOAD.getParent()));
        Files.createDirectories(interrupted.resolve(NeonSeventeenRestart.OVERRIDES.getParent()));
        Files.copy(Path.of(args[2]), interrupted.resolve(NeonSeventeenRestart.MOD));
        Files.copy(Path.of(args[2]), interrupted.resolve(NeonSeventeenRestart.PAYLOAD));
        Files.copy(Path.of(args[3]), interrupted.resolve(NeonSeventeenRestart.GUI));
        Files.copy(Path.of(args[4]), interrupted.resolve(NeonSeventeenRestart.GUI_PAYLOAD));
        Files.writeString(interrupted.resolve(NeonSeventeenRestart.OVERRIDES), updated);
        Path overrideJournal = interrupted.resolve(NeonSeventeenRestart.JOURNAL).resolve("overrides");
        Path modJournal = interrupted.resolve(NeonSeventeenRestart.JOURNAL).resolve("mod");
        Files.createDirectories(overrideJournal);
        Files.createDirectories(modJournal);
        Files.writeString(overrideJournal.resolve("original"), original);
        Files.writeString(overrideJournal.resolve("updated"), updated);
        Files.copy(Path.of(args[1]), modJournal.resolve("original"));
        Files.copy(Path.of(args[2]), modJournal.resolve("updated"));
        NeonSeventeenRestart.install(interrupted);
        HubSeasonFiles.check(interrupted.resolve(NeonSeventeenRestart.MOD), NeonSeventeenRestart.NEW_HASH);
        HubSeasonFiles.check(interrupted.resolve(NeonSeventeenRestart.GUI), NeonSeventeenRestart.NEW_GUI_HASH);
        require(Files.exists(modJournal.resolve("applied")), "Interrupted update did not finish");
        System.out.println("PASS: lock, installation, exclusion merge, backup, replay and conflicts");
    }

    private static void expectFailure(Action action) throws Exception {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        throw new AssertionError("Expected rejection");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Set<String> models(Path jarPath) throws Exception {
        Set<String> result = new TreeSet<>();
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            jar.stream().forEach(entry -> {
                String prefix = "assets/neon-wall-wonders-gwbzt3mk/models/item/";
                String name = entry.getName();
                if (name.startsWith(prefix) && name.endsWith(".json") && name.indexOf('/', prefix.length()) < 0) {
                    result.add("neon-wall-wonders-gwbzt3mk:" + name.substring(prefix.length(), name.length() - 5));
                }
            });
        }
        return result;
    }

    private interface Action { void run() throws Exception; }
}
