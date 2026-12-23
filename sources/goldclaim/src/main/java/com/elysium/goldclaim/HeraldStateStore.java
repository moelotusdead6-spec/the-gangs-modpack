package com.elysium.goldclaim;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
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
        int keyRedemptions;
        String bookInstance;
        final Set<String> collection = new HashSet<>();
        final Set<String> milestones = new HashSet<>();
        final Map<String, Integer> kitCounts = new HashMap<>();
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
    }

    private final Path file;
    private final ExecutorService writer = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "GoldClaim Herald state writer");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean writing = new AtomicBoolean();
    private final AtomicReference<String> pending = new AtomicReference<>();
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

    synchronized boolean markServerMilestone(String milestone, long threshold) {
        Long existing = this.data.serverMilestones.get(milestone);
        if (existing != null && existing >= threshold) return false;
        this.data.serverMilestones.put(milestone, threshold);
        this.dirty = true;
        return true;
    }

    synchronized void unmarkServerMilestone(String milestone) {
        this.dirty |= this.data.serverMilestones.remove(milestone) != null;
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

    synchronized int redeemKey(UUID uuid) {
        Player player = this.player(uuid);
        this.dirty = true;
        return ++player.keyRedemptions;
    }

    /** Issues a new Collection Log instance; every copy carrying an older instance becomes inert. */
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
