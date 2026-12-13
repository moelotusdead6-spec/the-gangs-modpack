import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

public final class MobPlushiesRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        byte[] mod = Files.readAllBytes(Path.of(args[1]));
        byte[] rules = Files.readAllBytes(Path.of(args[2]));
        Path target = root.resolve(ArmorClaimsRestart.EVENT_RULES);
        Files.copy(root.resolve(ArmorClaimsRestart.JOURNAL).resolve("event-plushie-rules/updated"),
                target, StandardCopyOption.REPLACE_EXISTING);
        MobPlushiesRestart.verifyReplacedInstallers(root);

        try (var channel = FileChannel.open(root.resolve("world/session.lock"), StandardOpenOption.WRITE);
                var lock = channel.lock()) {
            reject(() -> MobPlushiesRestart.install(root, mod, rules));
        }
        reject(() -> MobPlushiesRestart.install(root, new byte[] {1}, rules));
        Path duplicate = root.resolve("mods/duplicate-plushie.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(duplicate))) {
            jar.putNextEntry(new JarEntry("fabric.mod.json"));
            jar.write("{\"id\":\"gangsplushies\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            jar.closeEntry();
        }
        reject(() -> MobPlushiesRestart.install(root, mod, rules));
        Files.delete(duplicate);
        Files.writeString(target, "unexpected edit");
        reject(() -> MobPlushiesRestart.install(root, mod, rules));
        if (Files.exists(root.resolve(MobPlushiesRestart.JOURNAL))) throw new AssertionError("Conflict changed mod");
        Files.copy(root.resolve(ArmorClaimsRestart.JOURNAL).resolve("event-plushie-rules/updated"),
                target, StandardCopyOption.REPLACE_EXISTING);

        Path payload = root.resolve("test-payload");
        Path staged = payload.resolve(MobPlushiesRestart.NEW_MOD);
        Files.createDirectories(staged.getParent());
        Files.write(staged, mod);
        try (var channel = FileChannel.open(root.resolve("world/session.lock"), StandardOpenOption.WRITE);
                var lock = channel.lock()) {
            HubSeasonFiles.install(root, payload, root.resolve(MobPlushiesRestart.JOURNAL).resolve("mod"),
                    MobPlushiesRestart.NEW, MobPlushiesRestart.OLD);
        }
        MobPlushiesRestart.installCompatiblePending(root);
        MobPlushiesRestart.install(root, mod, rules);
        MobPlushiesRestart.installCompatiblePending(root);
        MobPlushiesRestart.install(root, mod, rules);
        HubSeasonFiles.check(root.resolve(MobPlushiesRestart.NEW_MOD), MobPlushiesRestart.NEW_HASH);
        HubSeasonFiles.check(target, MobPlushiesRestart.RULES_HASH);
        HubSeasonFiles.check(root.resolve(MobPlushiesRestart.JOURNAL).resolve("mod/originals").resolve(DisplayCaseFixRestart.MOD),
                DisplayCaseFixRestart.NEW_HASH);
        if (Files.exists(root.resolve(DisplayCaseFixRestart.MOD))) throw new AssertionError("Old plushie mod returned");
        HubSeasonFiles.check(root.resolve(EventLootRestart.EVENT_TABLE), EventLootRestart.NEW_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseRestart.RECIPE), DisplayCaseRestart.RECIPE_HASH);
        Files.writeString(target, "later edit");
        reject(() -> MobPlushiesRestart.install(root, mod, rules));
        if (!Files.readString(target).equals("later edit")) throw new AssertionError("Later edit overwritten");
        System.out.println("PASS: pending chain, lock, conflicts, exact backups, interrupted install and replay.");
    }

    private static void reject(Action action) throws Exception {
        try { action.run(); } catch (Exception expected) { return; }
        throw new AssertionError("Expected rejection");
    }

    interface Action { void run() throws Exception; }
}
