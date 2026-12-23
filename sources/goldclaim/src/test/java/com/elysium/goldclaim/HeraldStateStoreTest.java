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
            assertTrue(state.markServerMilestone("boss-kills:100", 100));
            assertFalse(state.markServerMilestone("boss-kills:100", 100));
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

    private Path path() {
        return this.folder.getRoot().toPath().resolve("herald-state.json");
    }
}
