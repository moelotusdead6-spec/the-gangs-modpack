package com.elysium.goldclaim;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class HeraldStateStore implements AutoCloseable {
    static final int VERSION = 1;
    static final long RETURN_AFTER_MILLIS = Duration.ofDays(30).toMillis();
    static final String PLAYERS_JOINED = "players joined";
    static final int JOIN_MILESTONE_STEP = 50;
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/HeraldState");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    enum Welcome { FIRST, RETURNING, NONE }
    record KitStreak(long id, int length) {}

    static final class Player {
        boolean seen;
        boolean welcomed;
        boolean welcomePending;
        boolean returnPending;
        long lastSeen;
        String theme = "Mid";
        long lastKitWeek = Long.MIN_VALUE;
        int kitStreak;
        long kitStreakId;
        String bookInstance;
        final Set<String> collection = new HashSet<>();
        // Boss entries already seeded from Hall of Fame history; later kills light entries only through live play.
        final Set<String> bossHistorySeeded = new HashSet<>();
        final Set<String> milestones = new HashSet<>();
        // Set once this player's playtime thresholds were silently baselined, so hours played before deploy never post.
        boolean playtimeSeeded;
        final Map<String, Integer> kitCounts = new HashMap<>();
    }

    /** One recap-worthy pull: a large plushie, rare artifact, or neon sign. */
    record Pull(String uuid, String name, String category, String item) {}

    /** Activity collected for the weekly recap since its last successful post. */
    static final class Recap {
        final List<Pull> pulls = new ArrayList<>();
        final Map<String, Integer> bossKills = new HashMap<>();
        final List<String> newPlayers = new ArrayList<>();
        final Map<String, Long> activeMillis = new HashMap<>();
        final Map<String, String> names = new HashMap<>();
    }

    record RecapSnapshot(List<Pull> pulls, Map<String, Integer> bossKills, List<String> newPlayers,
            Map<String, Long> activeMillis, Map<String, String> names) {
        boolean empty() {
            return this.pulls.isEmpty() && this.newPlayers.isEmpty()
                && this.bossKills.values().stream().allMatch(kills -> kills <= 0);
        }
    }

    static final class Data {
        int version = VERSION;
        final Map<String, Player> players = new HashMap<>();
        final Map<String, Integer> lifetimeCounters = new HashMap<>();
        final Map<String, Long> serverMilestones = new HashMap<>();
        final Map<String, Integer> weeklyCounters = new HashMap<>();
        long weeklyWindow;
        long weeklyPostedWindow = Long.MIN_VALUE;
        boolean weeklyDirty;
        Recap recap = new Recap();
        // Latest Sunday-recap boundary already handled (posted or empty); null until the first boot baselines it.
        Long recapBoundary;
        // Set once every existing player's per-player milestones were silently baselined on deploy.
        boolean milestonesSeeded;
    }

    private final Path file;
    private final ExecutorService writer = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "GoldClaim Herald state writer");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean writing = new AtomicBoolean();
    private final AtomicReference<String> pending = new AtomicReference<>();
    // Online-session start times; deliberately not persisted, so a crash never invents online time.
    private final Map<String, Long> activeSince = new HashMap<>();
    private Data data;
    private boolean dirty;
    private boolean closed;

    HeraldStateStore(Path file, Set<UUID> existingPlayers, long now) {
        this.file = file;
        this.data = this.load();
        if (this.data.players.isEmpty()) {
            for (UUID uuid : existingPlayers) {
                Player player = this.player(uuid);
                player.seen = true;
                player.welcomed = true;
                player.lastSeen = now;
            }
            this.dirty = !existingPlayers.isEmpty();
        } else {
            for (UUID uuid : existingPlayers) {
                Player player = this.player(uuid);
                if (!player.seen) {
                    player.seen = true;
                    player.welcomed = true;
                    player.lastSeen = now;
                    this.dirty = true;
                }
            }
        }
        // Thresholds passed before this milestone existed never post retroactively.
        if (!this.data.serverMilestones.containsKey(PLAYERS_JOINED)) this.reachJoinMilestones();
    }

    synchronized Welcome join(UUID uuid, boolean firstJoin, long now) {
        Player player = this.player(uuid);
        Welcome result = Welcome.NONE;
        if (!player.seen) {
            player.seen = true;
            if (firstJoin && !player.welcomed) {
                player.welcomePending = true;
                result = Welcome.FIRST;
            } else {
                player.welcomed = true;
            }
        } else if (player.welcomePending) {
            result = Welcome.FIRST;
        } else if (player.returnPending) {
            result = Welcome.RETURNING;
        } else if (player.welcomed && player.lastSeen > 0 && now - player.lastSeen >= RETURN_AFTER_MILLIS) {
            player.returnPending = true;
            result = Welcome.RETURNING;
        }
        player.lastSeen = now;
        this.dirty = true;
        return result;
    }

    synchronized boolean welcomePending(UUID uuid) {
        return this.player(uuid).welcomePending;
    }

    synchronized void welcomeDelivered(UUID uuid, boolean delivered) {
        Player player = this.player(uuid);
        if (delivered) {
            if (!player.welcomed) {
                this.increment(this.data.lifetimeCounters, "playersWelcomed");
                this.increment(this.data.weeklyCounters, "newPlayers");
                this.data.weeklyDirty = true;
            }

            player.welcomed = true;
            player.welcomePending = false;
        }
        this.dirty = true;
    }

    synchronized void lastSeen(UUID uuid, long now) {
        this.player(uuid).lastSeen = now;
        this.dirty = true;
    }

    synchronized boolean returnPending(UUID uuid) {
        return this.player(uuid).returnPending;
    }

    synchronized void returnWelcomeDelivered(UUID uuid, boolean delivered) {
        if (delivered) this.player(uuid).returnPending = false;
        this.dirty = true;
    }

    synchronized KitStreak claimWeeklyKit(UUID uuid, long week) {
        Player player = this.player(uuid);
        if (week <= player.lastKitWeek) return new KitStreak(player.kitStreakId, 0);
        if (player.lastKitWeek == week - 1) {
            player.kitStreak++;
        } else {
            player.kitStreak = 1;
            player.kitStreakId++;
        }
        player.lastKitWeek = week;
        this.dirty = true;
        return new KitStreak(player.kitStreakId, player.kitStreak);
    }

    synchronized boolean markPlayerMilestone(UUID uuid, String milestone) {
        boolean added = this.player(uuid).milestones.add(milestone);
        this.dirty |= added;
        return added;
    }

    synchronized void unmarkPlayerMilestone(UUID uuid, String milestone) {
        this.dirty |= this.player(uuid).milestones.remove(milestone);
    }

    /** Silently records milestones as already announced, so thresholds passed before now never post. */
    synchronized void seedPlayerMilestones(UUID uuid, Collection<String> milestones) {
        this.dirty |= this.player(uuid).milestones.addAll(milestones);
    }

    synchronized boolean hasPlayerMilestone(UUID uuid, String milestone) {
        Player player = this.data.players.get(uuid.toString());
        return player != null && player.milestones.contains(milestone);
    }

    /** True only the first time; the caller then baselines this player's playtime thresholds silently. */
    synchronized boolean markPlaytimeSeeded(UUID uuid) {
        Player player = this.player(uuid);
        if (player.playtimeSeeded) return false;
        player.playtimeSeeded = true;
        this.dirty = true;
        return true;
    }

    /** True only once per state file: the deploy-time silent baseline of every existing player's milestones. */
    synchronized boolean markMilestonesSeeded() {
        if (this.data.milestonesSeeded) return false;
        this.data.milestonesSeeded = true;
        this.dirty = true;
        return true;
    }

    synchronized Set<UUID> playerIds() {
        Set<UUID> ids = new HashSet<>();
        for (String id : this.data.players.keySet()) {
            try {
                ids.add(UUID.fromString(id));
            } catch (IllegalArgumentException corrupt) {
                LOGGER.warn("Skipping a Herald state entry with an invalid player UUID.");
            }
        }
        return ids;
    }

    synchronized KitStreak kitStreak(UUID uuid) {
        Player player = this.player(uuid);
        return new KitStreak(player.kitStreakId, player.kitStreak);
    }

    synchronized boolean seen(UUID uuid) {
        Player player = this.data.players.get(uuid.toString());
        return player != null && player.seen;
    }

    synchronized int joinedPlayers() {
        int joined = 0;
        for (Player player : this.data.players.values()) if (player.seen) joined++;
        return joined;
    }

    /**
     * Thresholds (every {@link #JOIN_MILESTONE_STEP} unique players) newly reached and now marked as posted.
     * The first call on a state without a record silently baselines every threshold already passed.
     */
    synchronized List<Integer> reachJoinMilestones() {
        int reached = this.joinedPlayers() / JOIN_MILESTONE_STEP * JOIN_MILESTONE_STEP;
        Long recorded = this.data.serverMilestones.get(PLAYERS_JOINED);
        if (recorded == null) {
            this.data.serverMilestones.put(PLAYERS_JOINED, (long)reached);
            this.dirty = true;
            return List.of();
        }
        List<Integer> due = new ArrayList<>();
        for (long threshold = recorded + JOIN_MILESTONE_STEP; threshold <= reached; threshold += JOIN_MILESTONE_STEP) {
            due.add((int)threshold);
        }
        if (!due.isEmpty()) {
            this.data.serverMilestones.put(PLAYERS_JOINED, (long)reached);
            this.dirty = true;
        }
        return due;
    }

    /** Re-opens an undelivered threshold so the next new player retries it; later posted thresholds stay. */
    synchronized void joinMilestoneUndelivered(int threshold) {
        Long recorded = this.data.serverMilestones.get(PLAYERS_JOINED);
        if (recorded != null && recorded >= threshold) {
            this.data.serverMilestones.put(PLAYERS_JOINED, (long)threshold - JOIN_MILESTONE_STEP);
            this.dirty = true;
        }
    }

    synchronized void recordKitClaim(UUID uuid, String kit) {
        Player player = this.player(uuid);
        player.kitCounts.merge(kit, 1, Math::addExact);
        this.dirty = true;
    }

    synchronized boolean recordCollection(UUID uuid, String category, String itemId) {
        boolean added = this.player(uuid).collection.add(category + ":" + itemId);
        this.dirty |= added;
        return added;
    }

    synchronized Set<String> collection(UUID uuid) {
        return Set.copyOf(this.player(uuid).collection);
    }

    /** True only the first time this boss entry is seeded from Hall of Fame history for this player. */
    synchronized boolean markBossHistorySeeded(UUID uuid, String entryId) {
        boolean added = this.player(uuid).bossHistorySeeded.add(entryId);
        this.dirty |= added;
        return added;
    }

    synchronized void recordCounter(String name, int amount) {
        if (amount <= 0) return;
        this.increment(this.data.lifetimeCounters, name, amount);
        this.increment(this.data.weeklyCounters, name, amount);
        this.data.weeklyDirty = true;
        this.dirty = true;
    }

    synchronized int counter(String name) {
        return this.data.lifetimeCounters.getOrDefault(name, 0);
    }

    synchronized void setTheme(UUID uuid, String theme) {
        this.player(uuid).theme = validTheme(theme) ? theme : "Mid";
        this.dirty = true;
    }

    synchronized String theme(UUID uuid) {
        String theme = this.player(uuid).theme;
        return validTheme(theme) ? theme : "Mid";
    }

    synchronized UUID issueBook(UUID uuid) {
        UUID instance = UUID.randomUUID();
        this.player(uuid).bookInstance = instance.toString();
        this.dirty = true;
        return instance;
    }

    synchronized UUID bookInstance(UUID uuid) {
        Player player = this.data.players.get(uuid.toString());
        if (player == null || player.bookInstance == null) return null;
        try {
            return UUID.fromString(player.bookInstance);
        } catch (IllegalArgumentException corrupt) {
            return null;
        }
    }

    synchronized Map<String, Integer> weeklySnapshot() {
        return Map.copyOf(this.data.weeklyCounters);
    }

    synchronized boolean weeklyHasActivity() {
        return !this.data.weeklyCounters.isEmpty()
            && this.data.weeklyCounters.values().stream().anyMatch(value -> value > 0);
    }

    synchronized boolean markWeeklyPosted(long window) {
        if (this.data.weeklyPostedWindow == window) return false;
        this.data.weeklyPostedWindow = window;
        this.data.weeklyCounters.clear();
        this.data.weeklyWindow = window;
        this.data.weeklyDirty = false;
        this.dirty = true;
        return true;
    }

    synchronized boolean weeklyDirty() {
        return this.data.weeklyDirty;
    }

    synchronized void recapPull(UUID uuid, String name, String category, String item) {
        Recap recap = this.recap();
        recap.pulls.add(new Pull(uuid.toString(), name, category, item));
        recap.names.put(uuid.toString(), name);
        this.dirty = true;
    }

    synchronized void recapBossKill(UUID uuid, String name) {
        Recap recap = this.recap();
        recap.bossKills.merge(uuid.toString(), 1, Math::addExact);
        recap.names.put(uuid.toString(), name);
        this.dirty = true;
    }

    synchronized void recapNewPlayer(UUID uuid, String name) {
        Recap recap = this.recap();
        if (!recap.newPlayers.contains(uuid.toString())) recap.newPlayers.add(uuid.toString());
        recap.names.put(uuid.toString(), name);
        this.dirty = true;
    }

    /** Starts counting online time for the recap's most-active player (real join-to-leave session time). */
    synchronized void sessionStart(UUID uuid, String name, long now) {
        this.activeSince.put(uuid.toString(), now);
        this.recap().names.put(uuid.toString(), name);
    }

    synchronized void sessionEnd(UUID uuid, long now) {
        Long since = this.activeSince.remove(uuid.toString());
        if (since != null && now > since) {
            this.recap().activeMillis.merge(uuid.toString(), now - since, Math::addExact);
            this.dirty = true;
        }
    }

    private void accrueSessions(long now) {
        for (Map.Entry<String, Long> session : this.activeSince.entrySet()) {
            if (now > session.getValue()) {
                this.recap().activeMillis.merge(session.getKey(), now - session.getValue(), Math::addExact);
                session.setValue(now);
                this.dirty = true;
            }
        }
    }

    /** Everything collected since the last successful recap, with online sessions counted up to now. */
    synchronized RecapSnapshot recapSnapshot(long now) {
        this.accrueSessions(now);
        Recap recap = this.recap();
        return new RecapSnapshot(List.copyOf(recap.pulls), Map.copyOf(recap.bossKills),
            List.copyOf(recap.newPlayers), Map.copyOf(recap.activeMillis), Map.copyOf(recap.names));
    }

    /**
     * True when a Sunday boundary newer than the last handled one has passed. The first call on a state without a
     * record baselines silently, so the first recap covers activity since this release was deployed.
     */
    synchronized boolean recapDue(long boundary) {
        if (this.data.recapBoundary == null) {
            this.data.recapBoundary = boundary;
            this.dirty = true;
            return false;
        }
        return boundary > this.data.recapBoundary;
    }

    /** Marks the boundary handled and removes exactly what was reported; activity since the snapshot stays. */
    synchronized void recapHandled(long boundary, RecapSnapshot reported) {
        if (this.data.recapBoundary != null && this.data.recapBoundary >= boundary) return;
        this.data.recapBoundary = boundary;
        Recap recap = this.recap();
        recap.pulls.subList(0, Math.min(reported.pulls().size(), recap.pulls.size())).clear();
        recap.newPlayers.removeAll(reported.newPlayers());
        reported.bossKills().forEach((uuid, kills) -> recap.bossKills.computeIfPresent(uuid,
            (ignored, total) -> total - kills > 0 ? total - kills : null));
        reported.activeMillis().forEach((uuid, millis) -> recap.activeMillis.computeIfPresent(uuid,
            (ignored, total) -> total - millis > 0 ? total - millis : null));
        recap.names.keySet().retainAll(this.recapParticipants(recap));
        if (!reported.empty()) {
            this.data.weeklyCounters.clear();
            this.data.weeklyPostedWindow = boundary;
            this.data.weeklyWindow = boundary;
            this.data.weeklyDirty = false;
        }
        this.dirty = true;
    }

    synchronized Long recapBoundary() {
        return this.data.recapBoundary;
    }

    private Set<String> recapParticipants(Recap recap) {
        Set<String> participants = new HashSet<>(recap.bossKills.keySet());
        participants.addAll(recap.newPlayers);
        participants.addAll(recap.activeMillis.keySet());
        participants.addAll(this.activeSince.keySet());
        for (Pull pull : recap.pulls) participants.add(pull.uuid());
        return participants;
    }

    private Recap recap() {
        if (this.data.recap == null) this.data.recap = new Recap();
        return this.data.recap;
    }

    synchronized void flushAsync() {
        if (this.closed || !this.dirty) return;
        this.dirty = false;
        this.pending.set(GSON.toJson(this.data));
        if (this.writing.compareAndSet(false, true)) this.writer.execute(this::writePending);
    }

    private void writePending() {
        try {
            String snapshot;
            while ((snapshot = this.pending.getAndSet(null)) != null) {
                this.write(snapshot);
            }
        } finally {
            this.writing.set(false);
            if (this.pending.get() != null && this.writing.compareAndSet(false, true)) {
                this.writer.execute(this::writePending);
            }
        }
    }

    private void write(String json) {
        Path temp = this.file.resolveSibling(this.file.getFileName() + ".tmp");
        Path backup = this.file.resolveSibling(this.file.getFileName() + ".bak");
        try {
            Files.createDirectories(this.file.getParent());
            Files.writeString(temp, json + "\n");
            if (Files.exists(this.file)) Files.copy(this.file, backup, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, this.file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            LOGGER.error("Could not atomically save Herald state to {}.", this.file, failure);
            try {
                Files.deleteIfExists(temp);
            } catch (IOException cleanupFailure) {
                LOGGER.warn("Could not remove temporary Herald state file {}.", temp, cleanupFailure);
            }
        }
    }

    private Data load() {
        Path backup = this.file.resolveSibling(this.file.getFileName() + ".bak");
        if (Files.exists(this.file)) {
            try {
                Data loaded = GSON.fromJson(Files.readString(this.file), Data.class);
                if (loaded == null || loaded.version != VERSION) throw new JsonParseException("Unsupported state version");
                return loaded;
            } catch (IOException | RuntimeException failure) {
                LOGGER.error("Herald state {} is corrupt or unsupported; trying its backup.", this.file, failure);
            }
        }
        if (Files.exists(backup)) {
            try {
                Data loaded = GSON.fromJson(Files.readString(backup), Data.class);
                if (loaded == null || loaded.version != VERSION) throw new JsonParseException("Unsupported backup version");
                LOGGER.warn("Recovered Herald state from backup {}.", backup);
                return loaded;
            } catch (IOException | RuntimeException failure) {
                LOGGER.error("Herald state backup {} is corrupt or unsupported; starting with empty state.", backup, failure);
            }
        }
        return new Data();
    }

    private Player player(UUID uuid) {
        return this.data.players.computeIfAbsent(uuid.toString(), ignored -> new Player());
    }

    private void increment(Map<String, Integer> counters, String key) {
        this.increment(counters, key, 1);
    }

    private void increment(Map<String, Integer> counters, String key, int amount) {
        counters.merge(key, amount, Math::addExact);
    }

    static boolean validTheme(String theme) {
        return "Light".equals(theme) || "Mid".equals(theme) || "Dark".equals(theme);
    }

    static int percent(int owned, int total) {
        if (total <= 0) return 0;
        return (int)Math.round(Math.min(Math.max(owned, 0), total) * 100.0 / total);
    }

    @Override
    public void close() {
        synchronized (this) {
            if (this.closed) return;
            this.closed = true;
            if (this.dirty) this.pending.set(GSON.toJson(this.data));
            this.dirty = false;
        }
        if (this.pending.get() != null && this.writing.compareAndSet(false, true)) {
            this.writer.execute(this::writePending);
        }
        this.writer.shutdown();
        try {
            if (!this.writer.awaitTermination(10, TimeUnit.SECONDS)) {
                this.writer.shutdownNow();
                LOGGER.error("Timed out saving Herald state to {} during shutdown.", this.file);
            }
        } catch (InterruptedException failure) {
            this.writer.shutdownNow();
            Thread.currentThread().interrupt();
            LOGGER.error("Interrupted while saving Herald state to {} during shutdown.", this.file);
        }
    }
}
