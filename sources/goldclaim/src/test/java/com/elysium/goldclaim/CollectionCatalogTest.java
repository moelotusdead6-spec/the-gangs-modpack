package com.elysium.goldclaim;

import static org.junit.Assert.*;

import com.mojang.brigadier.CommandDispatcher;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.command.ServerCommandSource;
import org.junit.Test;

public class CollectionCatalogTest {
    @Test
    public void bossCatalogListsEveryHallOfFameBossOnceIncludingBrutalBossesGaiaIIAndLogOnlyBosses() {
        var bosses = BossHallOfFame.catalog();
        assertEquals(58, bosses.size());
        assertEquals("Void Blossom", bosses.get("bosses_of_mass_destruction:void_blossom"));
        assertEquals("Frenzied Shade", bosses.get("soulsweapons:night_shade"));
        assertEquals("Warden", bosses.get("minecraft:warden"));
        assertEquals("Stalker", bosses.get("deeperdarker:stalker"));
        assertEquals("Karkinos", bosses.get("hybrid_aquatic:karkinos"));
        assertEquals("Shell Beast", bosses.get("hybrid_aquatic:shell_beast"));
        assertFalse(bosses.containsKey("minecraft:elder_guardian"));
        assertEquals("Guardian of Gaia", bosses.get("botania:doppleganger"));
        assertEquals("Guardian of Gaia II", bosses.get(BossHallOfFame.GAIA_II_ENTRY));
        assertEquals("Corvin the Rotten", bosses.get("minecraft:zombie#brutalbosses:zombieboss"));
        assertEquals(30, bosses.keySet().stream().filter(id -> id.contains("#brutalbosses:")).count());
        assertEquals(bosses.size(), Set.copyOf(bosses.values()).size());
        assertFalse(bosses.keySet().stream().anyMatch(id -> id.contains("dummyboss")));
        for (String id : bosses.keySet()) assertEquals(id, BossHallOfFame.entryId(id));
        assertEquals("minecraft:zombie#brutalbosses:zombieboss",
            BossHallOfFame.entryId("brutalbosses/brutalbosses:zombieboss"));
        assertEquals(BossHallOfFame.GAIA_II_ENTRY, BossHallOfFame.entryId("botania:doppleganger/hard"));
        String rsw = BossHallOfFame.entryId("brutalbosses/brutalbosses:gangs_rsw_enderman");
        assertEquals("minecraft:enderman#brutalbosses:gangs_rsw_enderman", rsw);
        assertEquals("Uzsahe the Endborn (RSW Enderman)", bosses.get(rsw));
        assertEquals("Uzsahe the Endborn", bosses.get("minecraft:vindicator#brutalbosses:endervindicatorboss"));
    }

    @Test
    public void excludesWithheldMobEntries() {
        var roster = JsonParser.parseString("""
            {"entries":[
              {"id":"visible_mob","name":"Visible Mob","labels":[]},
              {"id":"hidden_mob","name":"Hidden Mob","labels":["mob_withheld"]}
            ]}
            """).getAsJsonObject().getAsJsonArray("entries");
        var entries = new ArrayList<CollectionCatalog.Entry>();
        CollectionCatalog.addRoster(entries, new HashMap<>(), roster, CollectionCatalog.PLUSHIES, true);

        assertEquals(1, entries.size());
        assertEquals("visible_mob", entries.get(0).id());
    }

    @Test
    public void countsUniqueEntriesInTheExpectedCategoryOrder() {
        CollectionCatalog catalog = CollectionCatalog.of(List.of(
            new CollectionCatalog.Entry(CollectionCatalog.PLUSHIES, "p1", "Plushie"),
            new CollectionCatalog.Entry(CollectionCatalog.LARGE_PLUSHIES, "p1_large", "Large Plushie"),
            new CollectionCatalog.Entry(CollectionCatalog.LARGE_PLUSHIES, "p1_large", "Duplicate"),
            new CollectionCatalog.Entry(CollectionCatalog.BOSSES, "boss", "Boss")
        ));

        assertEquals(List.of(CollectionCatalog.PLUSHIES, CollectionCatalog.LARGE_PLUSHIES,
            CollectionCatalog.COSMETICS, CollectionCatalog.MOUNTS, CollectionCatalog.NEONS,
            CollectionCatalog.ARTIFACTS, CollectionCatalog.BOSSES), catalog.categories());
        assertEquals(Integer.valueOf(1), catalog.categoryCounts().get(CollectionCatalog.PLUSHIES));
        assertEquals(Integer.valueOf(1), catalog.categoryCounts().get(CollectionCatalog.LARGE_PLUSHIES));
        assertEquals(Integer.valueOf(1), catalog.categoryCounts().get(CollectionCatalog.BOSSES));
        assertEquals(3, catalog.entries().size());
        assertEquals("Large Plushie", catalog.get(CollectionCatalog.LARGE_PLUSHIES, "p1_large").name());
    }

    @Test
    public void snapshotListsObtainableEntriesWithServerOwnedFlagsAndNeverWithheldOnes() {
        var roster = JsonParser.parseString("""
            {"entries":[
              {"id":"owned_mob","name":"Owned Mob","labels":[]},
              {"id":"missing_mob","name":"Missing Mob","labels":[]},
              {"id":"secret_mob","name":"Secret Mob","labels":["mob_withheld"]}
            ]}
            """).getAsJsonObject().getAsJsonArray("entries");
        var entries = new ArrayList<CollectionCatalog.Entry>();
        CollectionCatalog.addRoster(entries, new HashMap<>(), roster, CollectionCatalog.PLUSHIES, true);
        CollectionCatalog catalog = CollectionCatalog.of(entries);
        Set<String> owned = Set.of(
            CollectionCatalog.key(CollectionCatalog.PLUSHIES, "owned_mob"),
            CollectionCatalog.key(CollectionCatalog.PLUSHIES, "secret_mob"));

        PacketByteBuf buffer = PacketByteBufs.create();
        try {
            assertTrue(CollectionLogNetworking.writeSnapshot(buffer, catalog, owned, "", 1, "Mid"));
            assertEquals(CollectionLogNetworking.PROTOCOL, buffer.readVarInt());
            buffer.readString();
            buffer.readVarInt();
            buffer.readString();
            assertEquals(7, buffer.readVarInt());
            List<String> sent = new ArrayList<>();
            int ownedCount = 0;
            for (String category : catalog.categories()) {
                assertEquals(category, buffer.readString());
                int count = buffer.readVarInt();
                for (int index = 0; index < count; index++) {
                    buffer.readString();
                    sent.add(buffer.readString());
                    if (buffer.readBoolean()) ownedCount++;
                }
            }
            assertFalse(buffer.isReadable());
            assertEquals(List.of("Missing Mob", "Owned Mob"), sent);
            assertEquals(1, ownedCount);
        } finally {
            buffer.release();
        }
    }

    @Test
    public void obtainableArtifactsMatchTheLiveEventRewardTableAndCoverChampionshipPools() throws Exception {
        var table = JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of(
            "..", "..", "config", "paxi", "datapacks", "gangs_kits", "data", "gangs", "loot_tables", "events", "reward.json")));
        var rewarded = new java.util.TreeSet<String>();
        var matcher = java.util.regex.Pattern.compile("\"(artifacts:[a-z_]+)\"").matcher(table.toString());
        while (matcher.find()) rewarded.add(matcher.group(1));

        assertEquals(rewarded, new java.util.TreeSet<>(CollectionCatalog.OBTAINABLE_ARTIFACTS));
        assertEquals(31, CollectionCatalog.OBTAINABLE_ARTIFACTS.size());
        assertTrue(CollectionCatalog.OBTAINABLE_ARTIFACTS.containsAll(ChampionshipService.UNCOMMON_ARTIFACTS));
        assertTrue(CollectionCatalog.OBTAINABLE_ARTIFACTS.containsAll(ChampionshipService.RARE_ARTIFACTS));
    }

    @Test
    public void containerTakesCreditOnlySurvivalNonPvpClickShiftClickAndSwap() {
        assertTrue(CollectionCredit.creditableAction(net.minecraft.screen.slot.SlotActionType.PICKUP));
        assertTrue(CollectionCredit.creditableAction(net.minecraft.screen.slot.SlotActionType.QUICK_MOVE));
        assertTrue(CollectionCredit.creditableAction(net.minecraft.screen.slot.SlotActionType.SWAP));
        assertFalse(CollectionCredit.creditableAction(net.minecraft.screen.slot.SlotActionType.CLONE));
        assertFalse(CollectionCredit.creditableAction(net.minecraft.screen.slot.SlotActionType.THROW));
        assertTrue(CollectionCredit.eligible(false, false));
        assertFalse(CollectionCredit.eligible(true, false));
        assertFalse(CollectionCredit.eligible(false, true));
    }

    @Test
    public void collectionLogRegistersOnlyTheTwoRequestedCommands() {
        CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
        CollectionLogCommand.register(dispatcher);

        assertTrue(dispatcher.getRoot().getChild("log") != null);
        assertTrue(dispatcher.getRoot().getChild("collection") != null);
        assertNull(dispatcher.getRoot().getChild("cl"));
    }

    private static com.google.gson.JsonObject modPlushies() throws Exception {
        try (var input = CollectionCatalog.class.getClassLoader()
                .getResourceAsStream(CollectionCatalog.PLUSHIE_MODS_RESOURCE)) {
            assertNotNull(input);
            return JsonParser.parseReader(new java.io.InputStreamReader(input,
                java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    public void modPlushieListIsUniqueExcludesWithheldItemsAndCoversEveryDistributedPlushie() throws Exception {
        var list = modPlushies();
        var entries = list.getAsJsonObject("entries");
        var aliases = list.getAsJsonObject("aliases");
        assertEquals(307, entries.size());
        assertEquals(213, aliases.size());
        var names = new java.util.HashSet<String>();
        for (var entry : entries.entrySet()) {
            String name = entry.getValue().getAsString();
            assertTrue("duplicate name " + name, names.add(name.toLowerCase(java.util.Locale.ROOT)));
            assertFalse("formatting code in " + name, name.contains("\u00a7"));
            assertTrue(entry.getKey().contains(":"));
        }
        for (var alias : aliases.entrySet()) {
            assertTrue(alias.getKey(), entries.has(alias.getValue().getAsString()));
            assertFalse(alias.getKey(), entries.has(alias.getKey()));
        }
        for (String withheld : List.of(RecipePolicy.PLAYER_PLUSHIE, "perfectplushies:player_plushie",
                "hybrid_aquatic:bull_shark_plushie", "hybrid_aquatic:template_plushie",
                "a_man_with_plushies:plush_box", "a_man_with_plushies:golden_plush_box")) {
            assertFalse(withheld, entries.has(withheld) || aliases.has(withheld));
        }
        var distributed = new java.util.TreeSet<String>();
        try (var files = java.nio.file.Files.walk(java.nio.file.Path.of("..", "..", "config", "paxi", "datapacks"))) {
            for (var file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                var matcher = java.util.regex.Pattern.compile("\"([a-z0-9_]+:[a-z0-9_/]*plush[a-z0-9_]*)\"")
                    .matcher(java.nio.file.Files.readString(file));
                while (matcher.find()) distributed.add(matcher.group(1));
            }
        }
        distributed.removeIf(id -> id.startsWith("gangsplushies:") || id.endsWith("plush_box"));
        assertFalse(distributed.isEmpty());
        for (String id : distributed) assertTrue("missing " + id, entries.has(id));
    }

    @Test
    public void modPlushiesSkipUnregisteredItemsAndVariantsCreditTheirBaseEntryOnly() {
        var list = JsonParser.parseString("""
            {"entries":{"a_man_with_plushies:white_sheep_plush":"White Sheep Plushie",
                        "absent:plushie":"Absent Plushie"},
             "aliases":{"a_man_with_plushies:white_sheep_plush_sheared":"a_man_with_plushies:white_sheep_plush",
                        "absent:variant":"absent:plushie"}}
            """).getAsJsonObject();
        var entries = new ArrayList<CollectionCatalog.Entry>();
        var aliases = new HashMap<String, String>();
        entries.add(new CollectionCatalog.Entry(CollectionCatalog.PLUSHIES, "steve", "Steve"));
        CollectionCatalog.addModPlushies(entries, aliases, list, id -> !id.startsWith("absent:"));
        CollectionCatalog catalog = CollectionCatalog.of(entries, aliases);

        assertEquals(2, catalog.entries(CollectionCatalog.PLUSHIES).size());
        assertNull(catalog.get(CollectionCatalog.PLUSHIES, "absent:plushie"));
        assertEquals(java.util.Map.of("a_man_with_plushies:white_sheep_plush_sheared",
            "a_man_with_plushies:white_sheep_plush"), aliases);
        assertEquals("a_man_with_plushies:white_sheep_plush",
            CollectionCredit.entry("a_man_with_plushies:white_sheep_plush_sheared", catalog).id());
        assertEquals("White Sheep Plushie",
            CollectionCredit.entry("a_man_with_plushies:white_sheep_plush", catalog).name());
        assertNull(CollectionCredit.entry(RecipePolicy.PLAYER_PLUSHIE, catalog));
        assertNull(CollectionCredit.entry("absent:variant", catalog));
    }
}
