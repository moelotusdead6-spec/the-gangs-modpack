import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

public final class ArmorClaimsRestartTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("world"));
        Files.createDirectories(root.resolve("mods"));
        Files.createFile(root.resolve(Path.of("world", "session.lock")));
        for (int index = 0; index < ArmorClaimsRestart.MODS.size(); index++) {
            var mod = ArmorClaimsRestart.MODS.get(index);
            Files.copy(Path.of(args[index + 1]), root.resolve("mods").resolve(mod.oldName()));
        }
        try (var channel = FileChannel.open(root.resolve(Path.of("world", "session.lock")), StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            fail(() -> ArmorClaimsRestart.installMods(root));
        }
        var cosmetics = ArmorClaimsRestart.MODS.get(1);
        Path oldCosmetics = root.resolve("mods").resolve(cosmetics.oldName());
        byte[] original = Files.readAllBytes(oldCosmetics);
        Files.writeString(oldCosmetics, "conflicting mod");
        fail(() -> ArmorClaimsRestart.installMods(root));
        if (Files.exists(root.resolve(ArmorClaimsRestart.JOURNAL))) {
            throw new AssertionError("Conflict changed a mod or created a journal");
        }
        Files.write(oldCosmetics, original);
        Path duplicate = root.resolve(Path.of("mods", "renamed-cosmetics.jar"));
        Files.write(duplicate, original);
        fail(() -> ArmorClaimsRestart.preflight(root));
        Files.delete(duplicate);
        ArmorClaimsRestart.preflight(root);
        ArmorClaimsRestart.installMods(root);
        ArmorClaimsRestart.installMods(root);
        for (int index = 0; index < ArmorClaimsRestart.MODS.size(); index++) {
            var mod = ArmorClaimsRestart.MODS.get(index);
            HubSeasonFiles.check(root.resolve("mods").resolve(mod.newName()), mod.newHash());
            if (Files.exists(root.resolve("mods").resolve(mod.oldName()))) throw new AssertionError("Old mod remains active");
            if (!Arrays.equals(Files.readAllBytes(Path.of(args[index + 1])),
                    Files.readAllBytes(root.resolve(ArmorClaimsRestart.JOURNAL).resolve(mod.id()).resolve(mod.oldName())))) {
                throw new AssertionError("Original mod backup differs");
            }
        }
        var goldclaim = ArmorClaimsRestart.MODS.get(0);
        Path goldTarget = root.resolve("mods").resolve(goldclaim.newName());
        Files.writeString(goldTarget, "subsequent edit");
        fail(() -> ArmorClaimsRestart.installMods(root));
        if (!Files.readString(goldTarget).equals("subsequent edit")) throw new AssertionError("Replay overwrote later edit");
        System.out.println("PASS: both mods, lock, cross-mod preflight, competing IDs, exact backups, replay and later conflicts.");
    }

    private static void fail(Action action) throws Exception {
        try {
            action.run();
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Expected rejection");
    }

    interface Action { void run() throws Exception; }
}
