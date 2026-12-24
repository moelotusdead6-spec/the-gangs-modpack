package com.elysium.goldclaim;

import static org.junit.Assert.*;

import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class MilestonesAndRecapTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    private static final long HOUR = 3_600_000L;
    private static final long WEEK = 7 * 24 * HOUR;
    // Sunday 2026-05-03 19:00 New York (EDT) = 23:00 UTC.
    private static final long SUNDAY = ZonedDateTime.parse("2026-05-03T19:00:00-04:00[America/New_York]")
        .toInstant().toEpochMilli();

    /** Records embeds instead of posting; {@code deliver} decides whether Discord "accepted" them. */
    private static final class FakePoster implements WeeklyRecap.Poster {
        final List<JsonObject> posted = new ArrayList<>();
        boolean deliver = true;

        @Override
        public boolean post(JsonObject embed, java.util.function.Consumer<Boolean> completion) {
            if (this.deliver) this.posted.add(embed);
            completion.accept(this.deliver);
            return this.deliver;
        }
    }

    private Path path() {
        return this.folder.getRoot().toPath().resolve("herald.json");
    }

    private static CollectionCatalog catalog(int plushies, int neons) {
        List<CollectionCatalog.Entry> entries = new ArrayList<>();
        for (int i = 0; i < plushies; i++) entries.add(new CollectionCatalog.Entry(CollectionCatalog.PLUSHIES, "p" + i, "P" + i));
        for (int i = 0; i < neons; i++) entries.add(new CollectionCatalog.Entry(CollectionCatalog.NEONS, "n" + i, "N" + i));
        return CollectionCatalog.of(entries);
    }

    private static void light(HeraldStateStore state, UUID player, String category, String prefix, int count) {
        for (int i = 0; i < count; i++) state.recordCollection(player, category, prefix + i);
    }

    private static List<String> keys(List<PlayerMilestones.Milestone> met) {
        return met.stream().map(PlayerMilestones.Milestone::key).toList();
    }

    @Test
    public void kitStreakPostsAt4_12_26_52ThenEvery52WeeksOnly() {
        List<Integer> fired = new ArrayList<>();
        for (int weeks = 1; weeks <= 260; weeks++) if (PlayerMilestones.kitStreak(weeks)) fired.add(weeks);
        assertEquals(List.of(4, 12, 26, 52, 104, 156, 208, 260), fired);
        assertEquals(List.of("kit-streak:3:4", "kit-streak:3:12", "kit-streak:3:26"),
            PlayerMilestones.kitStreakKeys(3, 30));
    }

    @Test
    public void collectionThresholdsAreExactAndCategoryCompletionIsOncePerCategory() {
        UUID player = new UUID(0, 1);
        CollectionCatalog catalog = catalog(100, 50);
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            light(state, player, CollectionCatalog.PLUSHIES, "p", 49);
            light(state, player, CollectionCatalog.NEONS, "n", 24);
            // 73 of 150 = 48.7%: plushies 10, log 25, no neon milestone yet.
            assertEquals(List.of("plushies:10", "log:25"), keys(PlayerMilestones.collection(state.collection(player), catalog)));
            state.recordCollection(player, CollectionCatalog.PLUSHIES, "p49");
            state.recordCollection(player, CollectionCatalog.NEONS, "n24");
            // 75 of 150 = exactly 50%.
            assertEquals(List.of("plushies:10", "plushies:50", "neons:25", "log:25", "log:50"),
                keys(PlayerMilestones.collection(state.collection(player), catalog)));
            light(state, player, CollectionCatalog.NEONS, "n", 50);
            assertTrue(keys(PlayerMilestones.collection(state.collection(player), catalog))
                .containsAll(List.of("neons:50", "category:" + CollectionCatalog.NEONS)));
            // Lit ids outside the catalog never count.
            state.recordCollection(player, CollectionCatalog.PLUSHIES, "not_in_catalog");
            assertFalse(keys(PlayerMilestones.collection(state.collection(player), catalog)).contains("log:75"));
        }
    }

    @Test
    public void announceCombinesSimultaneousMilestonesFiresOnceAndReopensUndelivered() {
        UUID player = new UUID(0, 2);
        CollectionCatalog catalog = catalog(10, 0);
        FakePoster poster = new FakePoster();
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            light(state, player, CollectionCatalog.PLUSHIES, "p", 10);
            var met = PlayerMilestones.collection(state.collection(player), catalog);
            poster.deliver = false;
            assertEquals(7, RecordingPipeline.announce(state, poster, player, "Alex", met).size());
            assertTrue(poster.posted.isEmpty());
            assertFalse(state.hasPlayerMilestone(player, "plushies:10"));
            poster.deliver = true;
            assertEquals(7, RecordingPipeline.announce(state, poster, player, "Alex", met).size());
            assertEquals(1, poster.posted.size());
            String description = poster.posted.get(0).get("description").getAsString();
            assertTrue(description.contains("collected **10 plushies**"));
            assertTrue(description.contains("completed the **Plushies** Collection Log category"));
            assertTrue(RecordingPipeline.announce(state, poster, player, "Alex", met).isEmpty());
            assertEquals(1, poster.posted.size());
            // No Discord endpoint (test scope): nothing posts and nothing is consumed.
            UUID other = new UUID(0, 3);
            assertTrue(RecordingPipeline.announce(state, null, other, "Steve",
                List.of(new PlayerMilestones.Milestone("plushies:10", "x"))).size() == 1);
            assertFalse(state.hasPlayerMilestone(other, "plushies:10"));
        }
    }

    @Test
    public void deploySeedingBaselinesEveryExistingPlayerSilentlyOnceAndSurvivesRestart() {
        UUID veteran = new UUID(0, 4);
        UUID newcomer = new UUID(0, 5);
        CollectionCatalog catalog = catalog(600, 50);
        FakePoster poster = new FakePoster();
        Path path = this.path();
        try (var state = new HeraldStateStore(path, Set.of(veteran), 0)) {
            light(state, veteran, CollectionCatalog.PLUSHIES, "p", 520);
            light(state, veteran, CollectionCatalog.NEONS, "n", 30);
            for (long week = 1; week <= 30; week++) state.claimWeeklyKit(veteran, week);
            RecordingPipeline.seedExistingMilestones(state, catalog);
            assertTrue(state.hasPlayerMilestone(veteran, "plushies:500"));
            assertTrue(state.hasPlayerMilestone(veteran, "kit-streak:1:26"));
            assertTrue(RecordingPipeline.announce(state, poster, veteran, "Vet",
                PlayerMilestones.collection(state.collection(veteran), catalog)).isEmpty());
            state.flushAsync();
        }
        try (var state = new HeraldStateStore(path, Set.of(veteran), 0)) {
            // A second boot never re-seeds (so later progress is not swallowed) and nothing re-fires.
            light(state, newcomer, CollectionCatalog.PLUSHIES, "p", 10);
            RecordingPipeline.seedExistingMilestones(state, catalog);
            assertFalse(state.hasPlayerMilestone(newcomer, "plushies:10"));
            assertTrue(RecordingPipeline.announce(state, poster, veteran, "Vet",
                PlayerMilestones.collection(state.collection(veteran), catalog)).isEmpty());
            assertEquals(List.of("collected **10 plushies**"), RecordingPipeline.announce(state, poster, newcomer,
                "New", PlayerMilestones.collection(state.collection(newcomer), catalog)));
            assertEquals(1, poster.posted.size());
            // The join-time resync used for history-lit entries is silent too.
            light(state, newcomer, CollectionCatalog.PLUSHIES, "p", 50);
            RecordingPipeline.seedCollectionMilestones(state, catalog, newcomer);
            assertTrue(state.hasPlayerMilestone(newcomer, "plushies:50"));
            assertEquals(1, poster.posted.size());
        }
    }

    @Test
    public void playtimeBaselinesSilentlyOnFirstCheckThenPostsEachNewThresholdOnce() {
        UUID player = new UUID(0, 6);
        long hour = PlayerMilestones.TICKS_PER_HOUR;
        FakePoster poster = new FakePoster();
        Path path = this.path();
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            RecordingPipeline.playtime(state, poster, player, "P", 120 * hour, true);
            assertTrue(poster.posted.isEmpty());
            assertTrue(state.hasPlayerMilestone(player, "playtime:100"));
            RecordingPipeline.playtime(state, poster, player, "P", 250 * hour, false);
            assertTrue(poster.posted.isEmpty());
            state.flushAsync();
        }
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            RecordingPipeline.playtime(state, poster, player, "P", 250 * hour, true);
            RecordingPipeline.playtime(state, poster, player, "P", 251 * hour, true);
            assertEquals(1, poster.posted.size());
            assertTrue(poster.posted.get(0).get("description").getAsString().contains("250 hours"));
        }
    }

    @Test
    public void recapBoundaryIsSunday7pmNewYorkAcrossDaylightSavingChanges() {
        assertEquals(SUNDAY, WeeklyRecap.latestBoundary(SUNDAY));
        assertEquals(SUNDAY - WEEK, WeeklyRecap.latestBoundary(SUNDAY - 1));
        assertEquals(SUNDAY, WeeklyRecap.latestBoundary(SUNDAY + 6 * 24 * HOUR));
        long dstStart = ZonedDateTime.parse("2026-03-08T19:00:00-04:00[America/New_York]").toInstant().toEpochMilli();
        long before = ZonedDateTime.parse("2026-03-01T19:00:00-05:00[America/New_York]").toInstant().toEpochMilli();
        assertEquals(dstStart, WeeklyRecap.latestBoundary(dstStart + HOUR));
        assertEquals(before, WeeklyRecap.latestBoundary(dstStart - HOUR));
        long dstEnd = ZonedDateTime.parse("2026-11-01T19:00:00-05:00[America/New_York]").toInstant().toEpochMilli();
        assertEquals(dstEnd, WeeklyRecap.latestBoundary(dstEnd + 3 * 24 * HOUR));
    }

    @Test
    public void recapBuildsWithTopPullsBossKillsNewPlayersAndNoInventedActivity() {
        UUID a = new UUID(0, 7);
        UUID b = new UUID(0, 8);
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            state.recapPull(a, "Alex", HallOfFame.RECAP_NEON, "Neon Creeper");
            state.recapPull(b, "Bea", ChampionshipService.Category.LARGE_PLUSHIE.name(), "Large Fox Plushie");
            state.recapPull(a, "Alex", ChampionshipService.Category.RARE_ARTIFACT.name(), "Kitty Slippers");
            state.recapBossKill(a, "Alex");
            state.recapBossKill(b, "Bea");
            state.recapBossKill(b, "Bea");
            state.recapNewPlayer(b, "Bea");
            List<String> text = HallOfFame.plainText(HallOfFame.recapEmbed(state.recapSnapshot(SUNDAY), SUNDAY));
            String all = String.join("\n", text);
            assertTrue(all, text.indexOf("  \uD83E\uDDF8 Bea \u2014 Large Fox Plushie")
                < text.indexOf("  \u2728 Alex \u2014 Kitty Slippers"));
            assertTrue(all, text.indexOf("  \u2728 Alex \u2014 Kitty Slippers")
                < text.indexOf("  \u26A1 Alex \u2014 Neon Creeper"));
            assertTrue(all, all.contains("3 boss kills") && all.contains("Top boss killer: Bea (2)"));
            assertTrue(all, all.contains("1 joined the gang: Bea"));
            assertFalse("no session data -> no most active", all.contains("Most active"));
            assertTrue(all, all.contains("Week ending Sunday, May 3 \u2022 7 PM Eastern"));

            state.sessionStart(a, "Alex", SUNDAY);
            all = String.join("\n", HallOfFame.plainText(HallOfFame.recapEmbed(state.recapSnapshot(SUNDAY + 2 * HOUR + 60_000), SUNDAY)));
            assertTrue(all, all.contains("Alex \u2014 2h 1m online"));
        }
    }

    @Test
    public void recapFirstBootBaselinesThenPostsOnceResetsAfterSuccessAndSkipsEmptyWeeks() {
        UUID a = new UUID(0, 9);
        FakePoster poster = new FakePoster();
        WeeklyRecap recap = new WeeklyRecap();
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            state.recapBossKill(a, "Alex");
            // Deploy mid-week after a Sunday: the first tick only baselines.
            assertFalse(recap.tick(state, poster, SUNDAY + HOUR));
            assertTrue(poster.posted.isEmpty());
            state.recapPull(a, "Alex", HallOfFame.RECAP_NEON, "Neon Sun");
            assertFalse(recap.tick(state, poster, SUNDAY + WEEK - 1));
            assertTrue(recap.tick(state, poster, SUNDAY + WEEK));
            assertEquals(1, poster.posted.size());
            assertFalse(recap.tick(state, poster, SUNDAY + WEEK + HOUR));
            assertTrue("counters reset after the successful post", state.recapSnapshot(SUNDAY + WEEK + HOUR).empty());
            // An empty week posts nothing.
            assertFalse(recap.tick(state, poster, SUNDAY + 2 * WEEK));
            assertEquals(1, poster.posted.size());
            assertEquals(Long.valueOf(SUNDAY + 2 * WEEK), state.recapBoundary());
        }
    }

    @Test
    public void failedPostKeepsCountersAndRetriesAfterTenMinutes() {
        UUID a = new UUID(0, 10);
        FakePoster poster = new FakePoster();
        WeeklyRecap recap = new WeeklyRecap();
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            recap.tick(state, poster, SUNDAY + HOUR);
            state.recapBossKill(a, "Alex");
            poster.deliver = false;
            assertFalse(recap.tick(state, poster, SUNDAY + WEEK));
            assertEquals(1, state.recapSnapshot(SUNDAY + WEEK).bossKills().get(a.toString()).intValue());
            poster.deliver = true;
            assertFalse(recap.tick(state, poster, SUNDAY + WEEK + WeeklyRecap.RETRY_MILLIS - 1));
            assertTrue(recap.tick(state, poster, SUNDAY + WEEK + WeeklyRecap.RETRY_MILLIS));
            assertEquals(1, poster.posted.size());
            assertTrue(state.recapSnapshot(SUNDAY + WEEK + WeeklyRecap.RETRY_MILLIS).empty());
        }
    }

    @Test
    public void missedSundaysCatchUpOnceOnNextBootNeverTwice() {
        UUID a = new UUID(0, 11);
        FakePoster poster = new FakePoster();
        Path path = this.path();
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            new WeeklyRecap().tick(state, poster, SUNDAY + HOUR);
            state.recapNewPlayer(a, "Alex");
            state.recapPull(a, "Alex", HallOfFame.RECAP_NEON, "Neon Moon");
            state.flushAsync();
        }
        // Server down across two Sundays; next boot is Tuesday.
        long tuesday = SUNDAY + 2 * WEEK + 2 * 24 * HOUR;
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            WeeklyRecap recap = new WeeklyRecap();
            assertTrue(recap.tick(state, poster, tuesday));
            assertFalse(recap.tick(state, poster, tuesday + HOUR));
            state.flushAsync();
        }
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            assertFalse(new WeeklyRecap().tick(state, poster, tuesday + 2 * HOUR));
        }
        assertEquals(1, poster.posted.size());
        assertTrue(poster.posted.get(0).toString().contains("Alex"));
        assertTrue(poster.posted.get(0).toString().contains("Neon Moon"));
    }

    @Test
    public void previewRendersThePendingRecapWithoutPostingOrResetting() {
        UUID a = new UUID(0, 12);
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            assertEquals(List.of("[Hall of Fame] Recap preview: empty week, nothing would post."),
                ChampionshipService.recapPreview(state, SUNDAY + HOUR));
            new WeeklyRecap().tick(state, new FakePoster(), SUNDAY + HOUR);
            state.recapBossKill(a, "Alex");
            Long boundary = state.recapBoundary();
            List<String> preview = ChampionshipService.recapPreview(state, SUNDAY + 2 * HOUR);
            assertEquals("[Hall of Fame] Recap preview (not posted):", preview.get(0));
            assertTrue(String.join("\n", preview).contains("Week ending Sunday, May 10"));
            assertEquals(boundary, state.recapBoundary());
            assertEquals(1, state.recapSnapshot(SUNDAY + 2 * HOUR).bossKills().get(a.toString()).intValue());
        }
    }
}
