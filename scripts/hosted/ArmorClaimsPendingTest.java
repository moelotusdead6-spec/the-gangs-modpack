import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

public final class ArmorClaimsPendingTest {
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("world"));
        Files.createFile(root.resolve(Path.of("world", "session.lock")));
        copy(Path.of(args[1]), root.resolve(EventLootRestart.EVENT_TABLE));
        for (var entry : PlushieShopConfigRestart.ENTRIES) {
            String updated = new String(PlushieShopConfigRestart.payload(entry), StandardCharsets.UTF_8);
            String original = entry.resource().equals("rules.json")
                ? updated.replace("\"chance\": 0.01", "\"chance\": 0.005")
                : updated.replace("\"restricted\": false", "\"restricted\": true");
            write(root.resolve(entry.path()), original);
            HubSeasonFiles.check(root.resolve(entry.path()), entry.oldHash());
        }
        copy(Path.of(args[2]), root.resolve(NeonSeventeenRestart.MOD));
        copy(Path.of(args[3]), root.resolve(NeonSeventeenRestart.PAYLOAD));
        copy(Path.of(args[4]), root.resolve(NeonSeventeenRestart.GUI));
        copy(Path.of(args[5]), root.resolve(NeonSeventeenRestart.GUI_PAYLOAD));
        copy(Path.of(args[6]), root.resolve(DisplayCaseFixRestart.MOD));
        write(root.resolve(NeonSeventeenRestart.OVERRIDES), "{\"denyItems\":{\"minecraft:stone\":true}}\n");
        write(root.resolve(DisplayCaseRestart.PACK).resolve("pack.mcmeta"), "{}\n");
        write(root.resolve(HubCollisionRestart.CONFIG), "mixin.entity.collisions.movement=true\n");
        for (int index = 0; index < ArmorClaimsRestart.MODS.size(); index++) {
            copy(Path.of(args[7 + index]), root.resolve("mods").resolve(ArmorClaimsRestart.MODS.get(index).oldName()));
        }
        ArmorClaimsRestart.preflight(root);
        ArmorClaimsRestart.installPending(root);
        ArmorClaimsRestart.installMods(root);
        ArmorClaimsRestart.installPending(root);
        ArmorClaimsRestart.installMods(root);
        HubSeasonFiles.check(root.resolve(EventLootRestart.EVENT_TABLE), EventLootRestart.NEW_HASH);
        for (var entry : PlushieShopConfigRestart.ENTRIES) {
            HubSeasonFiles.check(root.resolve(entry.path()),
                entry.path().equals(ArmorClaimsRestart.EVENT_RULES) ? ArmorClaimsRestart.EVENT_RULES_HASH : entry.newHash());
        }
        HubSeasonFiles.check(root.resolve(ArmorClaimsRestart.JOURNAL).resolve("event-plushie-rules").resolve("original"),
            ArmorClaimsRestart.EVENT_RULES_OLD_HASH);
        HubSeasonFiles.check(root.resolve(NeonSeventeenRestart.MOD), NeonSeventeenRestart.NEW_HASH);
        HubSeasonFiles.check(root.resolve(NeonSeventeenRestart.GUI), NeonSeventeenRestart.NEW_GUI_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseFixRestart.MOD), DisplayCaseFixRestart.NEW_HASH);
        HubSeasonFiles.check(root.resolve(DisplayCaseRestart.RECIPE), DisplayCaseRestart.RECIPE_HASH);
        for (var mod : ArmorClaimsRestart.MODS) HubSeasonFiles.check(root.resolve("mods").resolve(mod.newName()), mod.newHash());
        if (!Files.readString(root.resolve(HubCollisionRestart.CONFIG)).contains("movement=false")) {
            throw new AssertionError("Native collision settings were lost");
        }
        if (!Files.readString(root.resolve(NeonSeventeenRestart.OVERRIDES)).contains("minecraft:stone")) {
            throw new AssertionError("Existing shop exclusion was lost");
        }
        write(root.resolve(ArmorClaimsRestart.EVENT_RULES), "{}\n");
        try {
            ArmorClaimsRestart.installPending(root);
            throw new AssertionError("Changed event plushie rules were accepted");
        } catch (IllegalStateException expected) {
            if (!expected.getMessage().contains("Unexpected SHA-256")) throw expected;
        }
        System.out.println("PASS: unified pending event/plushie/shop/display/collision chain, both new mods and replay without GoldClaim downgrade.");
    }

    private static void copy(Path source, Path target) throws Exception {
        Files.createDirectories(target.getParent());
        Files.copy(source, target);
    }

    private static void write(Path target, String contents) throws Exception {
        Files.createDirectories(target.getParent());
        Files.writeString(target, contents);
    }
}
