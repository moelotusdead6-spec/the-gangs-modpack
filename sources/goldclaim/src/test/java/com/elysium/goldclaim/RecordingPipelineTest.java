package com.elysium.goldclaim;

import static org.junit.Assert.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class RecordingPipelineTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    private static final CollectionCatalog.Entry SHARK = new CollectionCatalog.Entry(
        CollectionCatalog.PLUSHIES, "hybrid_aquatic:tiger_shark_plushie", "Tiger Shark Plushie");
    private static final CollectionCatalog.Entry SHEEP = new CollectionCatalog.Entry(
        CollectionCatalog.PLUSHIES, "a_man_with_plushies:white_sheep_plush", "White Sheep Plushie");
    private static final String YOMACH = "minecraft:zombie#brutalbosses:zombietoxicboss";

    @Test
    public void singleNewEntrySendsTheExactMessageOnceAndDuplicatesStaySilent() {
        UUID player = new UUID(0, 1);
        CollectionUnlockNotice notices = new CollectionUnlockNotice();
        try (var state = this.state()) {
            assertTrue(RecordingPipeline.credit(state, notices, player, SHARK));
            assertEquals("Congratulations, your collection log has been updated \u2014 a new entry has been added: "
                + "Tiger Shark Plushie", notices.drain().get(player));
            assertFalse(RecordingPipeline.credit(state, notices, player, SHARK));
            assertFalse(RecordingPipeline.credit(state, notices, player, null));
            assertTrue(notices.drain().isEmpty());
        }
    }

    @Test
    public void entriesLitInTheSameTickBecomeOneCombinedMessagePerPlayer() {
        UUID player = new UUID(0, 2);
        UUID other = new UUID(0, 3);
        CollectionUnlockNotice notices = new CollectionUnlockNotice();
        try (var state = this.state()) {
            RecordingPipeline.credit(state, notices, player, SHARK);
            RecordingPipeline.credit(state, notices, player, SHEEP);
            RecordingPipeline.credit(state, notices, player, SHARK);
            RecordingPipeline.credit(state, notices, other, SHEEP);
            var messages = notices.drain();
            assertEquals(2, messages.size());
            assertEquals("Congratulations, your collection log has been updated \u2014 2 new entries have been added: "
                + "Tiger Shark Plushie, White Sheep Plushie", messages.get(player));
            assertTrue(messages.get(other).endsWith("a new entry has been added: White Sheep Plushie"));
            assertTrue(notices.drain().isEmpty());
        }
        assertEquals("Congratulations, your collection log has been updated \u2014 7 new entries have been added: "
            + "A, B, C, D, E and 2 more", CollectionUnlockNotice.message(List.of("A", "B", "C", "D", "E", "F", "G")));
    }

    private HeraldStateStore state() {
        return new HeraldStateStore(this.folder.getRoot().toPath().resolve("state.json"), Set.of(), 0);
    }

    private static CollectionCatalog bosses(boolean withNewBoss) {
        List<CollectionCatalog.Entry> entries = new java.util.ArrayList<>();
        BossHallOfFame.catalog().forEach((id, name) -> {
            if (withNewBoss || !id.equals(YOMACH)) {
                entries.add(new CollectionCatalog.Entry(CollectionCatalog.BOSSES, id, name));
            }
        });
        return CollectionCatalog.of(entries);
    }

    @Test
    public void bossHistorySeedsEachEntryOnceSoLaterCreativeKillsNeverLightAndNewBossesStillSeed() {
        UUID player = new UUID(0, 4);
        String zombie = "minecraft:zombie#brutalbosses:zombieboss";
        try (var state = this.state()) {
            state.recordCollection(player, CollectionCatalog.BOSSES, "minecraft:wither");
            // A catalog that lacks a boss still records its Hall of Fame kill; that kill lights once the boss is listed.
            RecordingPipeline.seedBossHistory(state, bosses(false), player, List.of(
                "brutalbosses/brutalbosses:zombietoxicboss",
                "bosses_of_mass_destruction:void_blossom", "brutalbosses/brutalbosses:zombieboss",
                "botania:doppleganger/hard", "brutalbosses/brutalbosses:dummyboss",
                "brutalbosses/brutalbosses:gangs_rsw_enderman"));
            assertEquals(Set.of("Bosses:minecraft:wither", "Bosses:bosses_of_mass_destruction:void_blossom",
                "Bosses:" + zombie, "Bosses:" + BossHallOfFame.GAIA_II_ENTRY,
                "Bosses:minecraft:enderman#brutalbosses:gangs_rsw_enderman"), state.collection(player));
            RecordingPipeline.seedBossHistory(state, bosses(true), player,
                List.of("brutalbosses/brutalbosses:zombietoxicboss"));
            assertTrue(state.collection(player).contains("Bosses:" + YOMACH));
        }
        try (var state = this.state()) {
            // After a restart, a creative kill (in history, never credited live) still does not light on rejoin.
            RecordingPipeline.seedBossHistory(state, bosses(true), player, List.of("minecraft:ender_dragon",
                "brutalbosses/brutalbosses:witchboss"));
            assertFalse(state.collection(player).contains("Bosses:minecraft:ender_dragon"));
            assertFalse(state.collection(player).contains("Bosses:minecraft:witch#brutalbosses:witchboss"));
            assertEquals(6, state.collection(player).size());
            // A survival kill credits live, exactly once.
            assertTrue(RecordingPipeline.recordBoss(state, bosses(true), player, "brutalbosses/brutalbosses:witchboss"));
            assertFalse(RecordingPipeline.recordBoss(state, bosses(true), player, "brutalbosses/brutalbosses:witchboss"));
            assertFalse(RecordingPipeline.recordBoss(state, bosses(true), player, "brutalbosses/brutalbosses:dummyboss"));
            assertTrue(state.collection(player).contains("Bosses:minecraft:witch#brutalbosses:witchboss"));
        }
    }

    @Test
    public void suppressesPickupRecordingInTestScopes() {
        AtomicBoolean consumed = new AtomicBoolean();
        RecordingPipeline.Event event = new RecordingPipeline.Pickup(null, null);

        RecordingPipeline.dispatch(event, true, false, ignored -> consumed.set(true));
        assertFalse(consumed.get());
        RecordingPipeline.dispatch(event, false, true, ignored -> consumed.set(true));
        assertFalse(consumed.get());

        RecordingPipeline.dispatch(event, false, false, ignored -> consumed.set(true));
        assertTrue(consumed.get());
    }
}
