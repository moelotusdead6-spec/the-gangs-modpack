package com.elysium.goldclaimclient;

import static org.junit.Assert.*;

import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import org.junit.Test;

public class CollectionLogClientTest {
    @Test
    public void brutalBossEntriesRenderTheirBaseMobWhileOtherBossesRenderThemselves() {
        assertEquals("minecraft:zombie", CollectionLogScreen.bossModel("minecraft:zombie#brutalbosses:zombieboss"));
        assertEquals("botania:doppleganger", CollectionLogScreen.bossModel("botania:doppleganger#hard"));
        assertEquals("bosses_of_mass_destruction:void_blossom",
            CollectionLogScreen.bossModel("bosses_of_mass_destruction:void_blossom"));
    }

    private static PacketByteBuf snapshot() {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(2);
        buffer.writeString("Plushies");
        buffer.writeVarInt(1);
        buffer.writeString("Mid");
        buffer.writeVarInt(7);
        for (String category : GoldClaimClient.CATEGORY_ORDER) {
            buffer.writeString(category);
            switch (category) {
                case "Plushies" -> {
                    buffer.writeVarInt(2);
                    buffer.writeString("owned_fox");
                    buffer.writeString("Owned Fox");
                    buffer.writeBoolean(true);
                    buffer.writeString("missing_fox");
                    buffer.writeString("Missing Fox");
                    buffer.writeBoolean(false);
                }
                case "Bosses" -> {
                    buffer.writeVarInt(1);
                    buffer.writeString("boss_fox");
                    buffer.writeString("Fox King");
                    buffer.writeBoolean(false);
                }
                default -> buffer.writeVarInt(0);
            }
        }
        return buffer;
    }

    private static List<String> names(List<CollectionLogData.Visible> visible) {
        return visible.stream().map(entry -> entry.entry().name()).toList();
    }

    @Test
    public void decodesMissingEntriesWithRealNamesAndServerOwnedFlags() {
        PacketByteBuf buffer = snapshot();
        try {
            CollectionLogData data = GoldClaimClient.decode(buffer);
            CollectionLogData.Category plushies = data.categories().get("Plushies");
            assertEquals(2, plushies.total());
            assertEquals(1, plushies.ownedCount());
            assertEquals(new CollectionLogData.Entry("missing_fox", "Missing Fox", false), plushies.entries().get(1));
        } finally {
            buffer.release();
        }
    }

    @Test
    public void searchFindsMissingEntriesGloballyAndWithinCategory() {
        PacketByteBuf buffer = snapshot();
        try {
            CollectionLogData data = GoldClaimClient.decode(buffer);
            List<String> order = GoldClaimClient.CATEGORY_ORDER;
            CollectionLogData.Filter all = CollectionLogData.Filter.ALL;

            assertEquals(List.of("Owned Fox", "Missing Fox", "Fox King"),
                names(data.visible(order, "Plushies", "fox", true, all)));
            assertEquals(List.of("Owned Fox", "Missing Fox"),
                names(data.visible(order, "Plushies", "fox", false, all)));
            assertEquals(List.of("Missing Fox", "Fox King"),
                names(data.visible(order, "Plushies", "fox", true, CollectionLogData.Filter.MISSING)));
            assertEquals(List.of("Owned Fox"),
                names(data.visible(order, "Plushies", "", true, CollectionLogData.Filter.OWNED)));
        } finally {
            buffer.release();
        }
    }

    @Test
    public void everythingCategoryListsAllEntriesAndHonoursSearchAndFilters() {
        PacketByteBuf buffer = snapshot();
        try {
            CollectionLogData data = GoldClaimClient.decode(buffer);
            List<String> order = GoldClaimClient.CATEGORY_ORDER;
            String everything = CollectionLogData.EVERYTHING;

            assertEquals(List.of("Owned Fox", "Missing Fox", "Fox King"),
                names(data.visible(order, everything, "", false, CollectionLogData.Filter.ALL)));
            assertEquals(List.of("Missing Fox", "Fox King"),
                names(data.visible(order, everything, "", false, CollectionLogData.Filter.MISSING)));
            assertEquals(List.of("Fox King"),
                names(data.visible(order, everything, "king", false, CollectionLogData.Filter.ALL)));
        } finally {
            buffer.release();
        }
    }

    @Test
    public void rejectsOldProtocolAndTrailingPacketData() {
        PacketByteBuf old = PacketByteBufs.create();
        PacketByteBuf trailing = snapshot();
        try {
            old.writeVarInt(1);
            assertThrows(IllegalArgumentException.class, () -> GoldClaimClient.decode(old));
            trailing.writeBoolean(true);
            assertThrows(IllegalArgumentException.class, () -> GoldClaimClient.decode(trailing));
        } finally {
            old.release();
            trailing.release();
        }
    }

    @Test
    public void overallPercentShowsRealValueAndNeverRoundsUp() {
        assertEquals("0.62", CollectionLogScreen.percent(15, 2407));
        assertEquals("<0.01", CollectionLogScreen.percent(1, 20000));
        assertEquals("0", CollectionLogScreen.percent(0, 2407));
        assertEquals("9.9", CollectionLogScreen.percent(999, 10000));
        assertEquals("99", CollectionLogScreen.percent(2406, 2407));
        assertEquals("100", CollectionLogScreen.percent(2407, 2407));
    }

    @Test
    public void otherModPlushiesUseTheirRegisteredItemIconWhileGangsRosterIdsUseNbtIcons() {
        assertTrue(CollectionLogScreen.isItemPlushie("hybrid_aquatic:tiger_shark_plushie"));
        assertFalse(CollectionLogScreen.isItemPlushie("pikachu"));
        assertFalse(CollectionLogScreen.isItemPlushie("pikachu_large"));
    }
}
