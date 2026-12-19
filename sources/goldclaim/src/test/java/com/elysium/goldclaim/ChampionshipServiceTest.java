package com.elysium.goldclaim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.elysium.goldclaim.ChampionshipService.Category;
import com.elysium.goldclaim.ChampionshipService.Reward;
import com.elysium.goldclaim.ChampionshipService.State;
import com.elysium.goldclaim.ChampionshipService.Store;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.Test;

public class ChampionshipServiceTest {
    private static final Path REPO = Path.of("..", "..");
    private static final long INTERVAL = ChampionshipService.REAL_INTERVAL_MS;

    @Test
    public void scoresEveryTierAndGuaranteedItemsScoreZero() {
        List<Reward> rewards = List.of(
            new Reward("gangsplushies:plushie", true, 1),
            new Reward("artifacts:pickaxe_heater", false, 1),
            new Reward("gangshats:sword_vine", false, 1),
            new Reward("artifacts:steadfast_spikes", false, 1),
            new Reward("wildernature:cod_catcher_banner", false, 1),
            new Reward("waystones:waystone", false, 1),
            new Reward("artifacts:rooted_boots", false, 1),
            // Guaranteed loot: normal plushies, Boots of Lightness, fossils, food etc. all score 0.
            new Reward("gangsplushies:plushie", false, 1),
            new Reward("gangsboots:boots_of_swiftness", false, 1),
            new Reward("alexscaves:amber_curiosity", false, 1),
            new Reward("minecraft:golden_apple", false, 1));
        ChampionshipService.Tally tally = ChampionshipService.score(rewards, 1);
        assertEquals(40 + 15 + 10 + 5 + 3 + 3 + 3 + 1, tally.points);
        assertEquals(1, tally.count(Category.LARGE_PLUSHIE));
        assertEquals(1, tally.count(Category.RARE_ARTIFACT));
        assertEquals(1, tally.count(Category.BOW_STAFF));
        assertEquals(0, ChampionshipService.score(List.of(new Reward("gangsboots:boots_of_swiftness", false, 1)), 0).points);
    }

    @Test
    public void artifactTiersAreExactlyTheConfiguredLists() {
        assertEquals(13, ChampionshipService.COMMON_ARTIFACTS.size());
        assertEquals(12, ChampionshipService.UNCOMMON_ARTIFACTS.size());
        assertEquals(6, ChampionshipService.RARE_ARTIFACTS.size());
        Set<String> all = new HashSet<>(ChampionshipService.COMMON_ARTIFACTS);
        all.addAll(ChampionshipService.UNCOMMON_ARTIFACTS);
        all.addAll(ChampionshipService.RARE_ARTIFACTS);
        assertEquals("tiers must not overlap", 31, all.size());
    }

    @Test
    public void largePlushieDetectionUsesPlushieNbt() {
        assertFalse(ChampionshipService.isLargePlushie(null));
        NbtCompound normal = plushie("gangsplushies:rsw_chests_villager", "");
        assertFalse(ChampionshipService.isLargePlushie(normal));
        assertTrue(ChampionshipService.isLargePlushie(plushie("gangsplushies:mob_zombie_large", "")));
        assertTrue(ChampionshipService.isLargePlushie(plushie("gangsplushies:pikachu", "cobblemon:pikachu")));
    }

    private static NbtCompound plushie(String id, String model) {
        NbtCompound data = new NbtCompound();
        data.putString("Id", id);
        data.putString("ModelId", model);
        NbtCompound nbt = new NbtCompound();
        nbt.put("Plushie", data);
        return nbt;
    }

    @Test
    public void rewardTableMatchesScoringAssumptions() throws Exception {
        JsonObject table = JsonParser.parseString(Files.readString(REPO.resolve(
            "config/paxi/datapacks/gangs_kits/data/gangs/loot_tables/events/reward.json"))).getAsJsonObject();
        JsonArray pools = table.getAsJsonArray("pools");
        Set<String> artifacts = new HashSet<>();
        for (int index = 0; index < pools.size(); index++) {
            JsonObject pool = pools.get(index).getAsJsonObject();
            boolean chance = pool.has("conditions") && pool.getAsJsonArray("conditions").size() > 0;
            for (JsonElement element : pool.getAsJsonArray("entries")) {
                JsonObject entry = element.getAsJsonObject();
                String name = entry.has("name") ? entry.get("name").getAsString() : "";
                boolean large = entry.toString().contains("event_large");
                if (name.startsWith("artifacts:")) {
                    artifacts.add(name);
                    assertTrue("artifact pools are the two rolled artifact pools", index == 2 || index == 3);
                } else if (ChampionshipService.categorize(name, large) != null) {
                    assertTrue(name + " is scored, so it must come from a chance pool (pool " + index + ")", chance);
                }
                if (name.equals("gangsplushies:plushie") && !chance) {
                    assertFalse("guaranteed plushies are never large", large);
                }
            }
        }
        Set<String> expected = new HashSet<>(ChampionshipService.COMMON_ARTIFACTS);
        expected.addAll(ChampionshipService.UNCOMMON_ARTIFACTS);
        expected.addAll(ChampionshipService.RARE_ARTIFACTS);
        assertEquals(expected, artifacts);
        JsonObject fossil = pools.get(7).getAsJsonObject();
        assertFalse("fossil pool is guaranteed (no chance condition), so fossils score 0",
            fossil.has("conditions") && fossil.getAsJsonArray("conditions").size() > 0);
        assertEquals(1, fossil.get("rolls").getAsInt());
    }

    @Test
    public void guaranteedPlushiePoolNeverRollsLarges() throws Exception {
        JsonObject rules = JsonParser.parseString(Files.readString(REPO.resolve("config/gangsplushies/rules.json"))).getAsJsonObject();
        boolean largeOverride = false;
        for (JsonElement element : rules.getAsJsonArray("overrides")) {
            JsonObject override = element.getAsJsonObject();
            String match = override.get("match").getAsString();
            if (match.contains("large")) {
                largeOverride = true;
                assertTrue(match + " must set explicit pools", override.has("pools"));
                for (JsonElement pool : override.getAsJsonArray("pools")) {
                    assertFalse(match + " must not be in the guaranteed rsw_chests pool", pool.getAsString().equals("rsw_chests"));
                }
            }
        }
        assertTrue(largeOverride);
    }

    @Test
    public void countdownShowsFiveMinuteOneMinuteAndPerSecondTitles() {
        assertEquals("Drops In 5 Minutes!", ChampionshipService.countdownTitle(301, 300));
        assertEquals("Drops In 1 Minute!", ChampionshipService.countdownTitle(61, 60));
        assertEquals("Drops in 10!", ChampionshipService.countdownTitle(11, 10));
        assertEquals("9!", ChampionshipService.countdownTitle(10, 9));
        assertEquals("1!", ChampionshipService.countdownTitle(2, 1));
        assertNull(ChampionshipService.countdownTitle(200, 199));
        // A lag spike that skips several seconds shows only the latest number, never a burst.
        assertEquals("3!", ChampionshipService.countdownTitle(8, 3));
        assertEquals(2, ChampionshipService.ceilSeconds(1_001));
    }

    @Test
    public void sessionRunsExactlyFiveDropsAndNeverResetsPoints() {
        Store store = new Store();
        ChampionshipService.Standing standing = new ChampionshipService.Standing();
        standing.points = 99;
        store.players.put("a", standing);
        assertEquals(ChampionshipService.StartResult.STARTED,
            ChampionshipService.start(store, 1_000, 0, INTERVAL, false, null, null));
        assertEquals(1_000, store.session.nextDueAt);
        assertEquals(ChampionshipService.StartResult.ALREADY_RUNNING,
            ChampionshipService.start(store, 2_000, 0, INTERVAL, false, null, null));
        long now = 1_000;
        for (int drop = 1; drop <= 4; drop++) {
            assertFalse(ChampionshipService.advance(store.session, now));
            assertEquals(now + INTERVAL, store.session.nextDueAt);
            now += INTERVAL;
        }
        assertTrue(ChampionshipService.advance(store.session, now));
        assertEquals(State.COMPLETED, store.session.state);
        assertEquals(ChampionshipService.StartResult.COMPLETED_TONIGHT,
            ChampionshipService.start(store, now + 60_000, 0, INTERVAL, false, null, null));
        assertEquals(ChampionshipService.ResumeResult.NOTHING_TO_RESUME, ChampionshipService.resume(store, now, 0));
        // Night two: a new session, same championship totals.
        assertEquals(ChampionshipService.StartResult.STARTED,
            ChampionshipService.start(store, 1_000 + ChampionshipService.SAME_NIGHT_MS, 0, INTERVAL, true, "Bye", null));
        assertEquals(99, store.players.get("a").points);
        assertTrue(store.session.finalSession);
        assertEquals(0, store.session.dropsFired);
    }

    @Test
    public void stopAndRestartTheSameNightCannotAddDrops() {
        Store store = new Store();
        ChampionshipService.start(store, 0, 0, INTERVAL, false, null, null);
        ChampionshipService.advance(store.session, 0);
        ChampionshipService.advance(store.session, INTERVAL);
        assertTrue(ChampionshipService.stop(store));
        assertFalse(ChampionshipService.stop(store));
        assertEquals(ChampionshipService.StartResult.RESUME_REQUIRED,
            ChampionshipService.start(store, INTERVAL + 5_000, 0, INTERVAL, false, null, null));
        assertEquals(ChampionshipService.ResumeResult.RESUMED, ChampionshipService.resume(store, INTERVAL + 5_000, 0));
        // Resuming soon after a drop keeps the original spacing.
        assertEquals(2 * INTERVAL, store.session.nextDueAt);
        assertEquals(2, store.session.dropsFired);
        ChampionshipService.advance(store.session, 2 * INTERVAL);
        ChampionshipService.advance(store.session, 3 * INTERVAL);
        assertTrue(ChampionshipService.advance(store.session, 4 * INTERVAL));
        assertEquals(5, store.session.dropsFired);
    }

    @Test
    public void restartMidEventIsInterruptedNotResumedOrDropped() {
        Store store = new Store();
        ChampionshipService.start(store, 0, 0, INTERVAL, true, null, null);
        ChampionshipService.advance(store.session, 0);
        assertTrue(ChampionshipService.interruptOnBoot(store));
        assertEquals(State.INTERRUPTED, store.session.state);
        assertEquals(1, store.session.dropsFired);
        assertFalse(ChampionshipService.interruptOnBoot(store));
        long late = 3 * INTERVAL;
        assertEquals(ChampionshipService.ResumeResult.RESUMED, ChampionshipService.resume(store, late, 120_000));
        assertEquals(late + 120_000, store.session.nextDueAt);
        assertTrue("final flag survives the interruption", store.session.finalSession);
    }

    @Test
    public void leaderboardBreaksTiesByLargesThenRares() {
        Store store = new Store();
        store.players.put("1", standing("Alpha", 50, 0, 3));
        store.players.put("2", standing("Bravo", 50, 1, 0));
        store.players.put("3", standing("Charlie", 50, 0, 4));
        store.players.put("4", standing("Delta", 60, 0, 0));
        List<String> order = new ArrayList<>();
        for (Map.Entry<String, ChampionshipService.Standing> entry : ChampionshipService.leaderboard(store)) {
            order.add(entry.getValue().name);
        }
        assertEquals(List.of("Delta", "Bravo", "Charlie", "Alpha"), order);
    }

    private static ChampionshipService.Standing standing(String name, int points, int larges, int rares) {
        ChampionshipService.Standing standing = new ChampionshipService.Standing();
        standing.name = name;
        standing.points = points;
        standing.larges = larges;
        standing.rares = rares;
        return standing;
    }

    @Test
    public void onlyConsoleOrOwnerTypingIsAdmin() {
        UUID other = UUID.randomUUID();
        assertTrue(ChampionshipService.adminIdentity(true, null, false));
        assertTrue(ChampionshipService.adminIdentity(false, ChampionshipService.OWNER, true));
        assertFalse("ops/mods are not admins", ChampionshipService.adminIdentity(false, other, true));
        assertFalse("execute as the owner from another player", ChampionshipService.adminIdentity(false, other, false));
        assertFalse("owner executing as someone else", ChampionshipService.adminIdentity(false, ChampionshipService.OWNER, false));
        assertFalse("rcon/command blocks", ChampionshipService.adminIdentity(false, null, false));
    }
}
