package com.elysium.goldclaim;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class HeraldStateStoreTest {
    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void seedsExistingPlayersWithoutWelcomeAndWelcomesNewPlayerOnce() {
        UUID regular = new UUID(0, 1);
        UUID newcomer = new UUID(0, 2);
        long now = 1_800_000_000_000L;
        try (var state = new HeraldStateStore(this.path(), Set.of(regular), now)) {
            assertEquals(HeraldStateStore.Welcome.NONE, state.join(regular, false, now + 1));
            assertEquals(HeraldStateStore.Welcome.FIRST, state.join(newcomer, true, now + 1));
            assertEquals(HeraldStateStore.Welcome.FIRST, state.join(newcomer, true, now + 2));
            state.welcomeDelivered(newcomer, true);
            assertEquals(HeraldStateStore.Welcome.NONE, state.join(newcomer, false, now + 3));
        }
    }

    @Test
    public void returnWelcomeUsesPersistedLastSeenAndDoesNotOverlapFirstWelcome() {
        UUID player = new UUID(0, 3);
        long now = 1_800_000_000_000L;
        Path path = this.path();
        try (var state = new HeraldStateStore(path, Set.of(player), now)) {
            assertEquals(HeraldStateStore.Welcome.NONE, state.join(player, false, now + 1));
            state.lastSeen(player, now + 2);
            state.flushAsync();
        }
        try (var state = new HeraldStateStore(path, Set.of(), now + 2 + HeraldStateStore.RETURN_AFTER_MILLIS)) {
            assertEquals(HeraldStateStore.Welcome.RETURNING,
                state.join(player, false, now + 2 + HeraldStateStore.RETURN_AFTER_MILLIS));
            state.returnWelcomeDelivered(player, true);
            assertEquals(HeraldStateStore.Welcome.NONE,
                state.join(player, false, now + 3 + HeraldStateStore.RETURN_AFTER_MILLIS));
        }
    }

    @Test
    public void weeklyKitStreakBreaksOnMissAndDoesNotDoubleCountClaims() {
        UUID player = new UUID(0, 4);
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            HeraldStateStore.KitStreak start = state.claimWeeklyKit(player, 100);
            assertEquals(1, start.length());
            assertEquals(0, state.claimWeeklyKit(player, 100).length());
            assertEquals(2, state.claimWeeklyKit(player, 101).length());
            HeraldStateStore.KitStreak restarted = state.claimWeeklyKit(player, 104);
            assertEquals(1, restarted.length());
            assertEquals(start.id() + 1, restarted.id());
            assertEquals(2, state.claimWeeklyKit(player, 105).length());
        }
    }

    @Test
    public void collectionAndMilestonesAreIdempotentAndThemesFailClosed() throws Exception {
        UUID player = new UUID(0, 5);
        Path path = this.path();
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            assertTrue(state.recordCollection(player, "neons", "neon:visor"));
            assertFalse(state.recordCollection(player, "neons", "neon:visor"));
            assertEquals(Set.of("neons:neon:visor"), state.collection(player));
            assertTrue(state.markPlayerMilestone(player, "overall:25"));
            assertFalse(state.markPlayerMilestone(player, "overall:25"));
            state.setTheme(player, "Dark");
            assertEquals("Dark", state.theme(player));
            state.setTheme(player, "unrecognized");
            assertEquals("Mid", state.theme(player));
        }
        assertTrue(Files.exists(path));
        assertFalse(Files.exists(path.resolveSibling(path.getFileName() + ".bak")));
        assertEquals(0, HeraldStateStore.percent(0, 0));
        assertEquals(100, HeraldStateStore.percent(5, 5));
    }

    @Test
    public void reissuingTheCollectionLogInvalidatesOlderCopiesAcrossRestarts() {
        UUID owner = new UUID(0, 6);
        UUID other = new UUID(0, 7);
        Path path = this.path();
        net.minecraft.nbt.NbtCompound first = new net.minecraft.nbt.NbtCompound();
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            assertNull(state.bookInstance(owner));
            first.putUuid("Owner", owner);
            first.putUuid("Instance", state.issueBook(owner));
            assertEquals(CollectionLogBook.Status.VALID, CollectionLogBook.status(first, owner, state));
            assertEquals(CollectionLogBook.Status.OTHER_OWNER, CollectionLogBook.status(first, other, state));
            state.issueBook(owner);
            state.flushAsync();
        }
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            assertNotNull(state.bookInstance(owner));
            assertEquals(CollectionLogBook.Status.STALE, CollectionLogBook.status(first, owner, state));
            assertEquals(CollectionLogBook.Status.NOT_A_LOG,
                CollectionLogBook.status(new net.minecraft.nbt.NbtCompound(), owner, state));
        }
    }

    @Test
    public void summonNeverDuplicatesACarriedBookAndRefusesWhenFull() {
        assertEquals(CollectionLogBook.Summon.ALREADY_CARRIED, CollectionLogBook.plan(true, true, false, true));
        assertEquals(CollectionLogBook.Summon.INVENTORY_FULL, CollectionLogBook.plan(false, true, false, false));
        assertEquals(CollectionLogBook.Summon.MOVE_FROM_ENDER_CHEST, CollectionLogBook.plan(false, true, true, true));
        assertEquals(CollectionLogBook.Summon.COOLDOWN, CollectionLogBook.plan(false, false, true, true));
        assertEquals(CollectionLogBook.Summon.ISSUE, CollectionLogBook.plan(false, false, true, false));
    }

    @Test
    public void weeklyRecapCountersStillCountAfterServerMilestonePostingWasRemoved() {
        UUID newcomer = new UUID(0, 9);
        try (var state = new HeraldStateStore(this.path(), Set.of(), 0)) {
            state.recordCounter("bossKills", 1);
            state.recordCounter("bossKills", 1);
            state.recordCounter("largePlushies", 1);
            state.recordCounter("neonFinds", 1);
            state.join(newcomer, true, 1);
            state.welcomeDelivered(newcomer, true);
            state.reachJoinMilestones();
            var weekly = state.weeklySnapshot();
            assertEquals(Integer.valueOf(2), weekly.get("bossKills"));
            assertEquals(Integer.valueOf(1), weekly.get("largePlushies"));
            assertEquals(Integer.valueOf(1), weekly.get("neonFinds"));
            assertEquals(Integer.valueOf(1), weekly.get("newPlayers"));
            assertEquals(2, state.counter("bossKills"));
            assertEquals(1, state.counter("playersWelcomed"));
            assertTrue(state.weeklyHasActivity());
        }
    }

    @Test
    public void joinMilestonesBaselinePassedThresholdsAndPostEachFiftyOnceAcrossRestarts() {
        Path path = this.path();
        Set<UUID> existing = new java.util.HashSet<>();
        for (int i = 0; i < 149; i++) existing.add(new UUID(1, i));
        try (var state = new HeraldStateStore(path, existing, 0)) {
            assertEquals(149, state.joinedPlayers());
            assertEquals(java.util.List.of(), state.reachJoinMilestones());
            state.join(new UUID(2, 0), true, 1);
            assertEquals(java.util.List.of(150), state.reachJoinMilestones());
            assertEquals(java.util.List.of(), state.reachJoinMilestones());
            state.join(new UUID(2, 0), false, 2);
            assertEquals(java.util.List.of(), state.reachJoinMilestones());
            state.flushAsync();
        }
        try (var state = new HeraldStateStore(path, Set.of(), 3)) {
            assertEquals(java.util.List.of(), state.reachJoinMilestones());
            for (int i = 1; i < 50; i++) state.join(new UUID(2, i), true, 4);
            assertEquals(java.util.List.of(), state.reachJoinMilestones());
            state.join(new UUID(2, 50), true, 5);
            assertEquals(java.util.List.of(200), state.reachJoinMilestones());
            state.joinMilestoneUndelivered(200);
            assertEquals(java.util.List.of(200), state.reachJoinMilestones());
        }
    }

    @Test
    public void legacyServerMilestonesAndKeyCountsLoadWithoutRefiring() throws Exception {
        UUID player = new UUID(0, 8);
        Path path = this.path();
        Files.writeString(path, """
            {"version":1,"players":{"%s":{"seen":true,"welcomed":true,"keyRedemptions":10,
              "milestones":["keys:10","kit-streak:1:4"],"collection":["Cosmetics:gangs:rare_hat"]}},
             "lifetimeCounters":{"bossKills":120,"largePlushies":11,"neonSigns":12},
             "serverMilestones":{"boss kills":100,"large plushies collected":10,"neon signs":10}}
            """.formatted(player));
        try (var state = new HeraldStateStore(path, Set.of(), 0)) {
            assertEquals(java.util.List.of(), state.reachJoinMilestones());
            assertFalse(state.markPlayerMilestone(player, "kit-streak:1:4"));
            assertFalse(state.recordCollection(player, "Cosmetics", "gangs:rare_hat"));
            assertEquals(120, state.counter("bossKills"));
            state.flushAsync();
        }
        assertFalse(Files.readString(path).contains("keyRedemptions"));
    }

    private Path path() {
        return this.folder.getRoot().toPath().resolve("herald-state.json");
    }
}
