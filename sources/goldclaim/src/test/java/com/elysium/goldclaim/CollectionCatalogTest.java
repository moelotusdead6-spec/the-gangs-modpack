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
}
