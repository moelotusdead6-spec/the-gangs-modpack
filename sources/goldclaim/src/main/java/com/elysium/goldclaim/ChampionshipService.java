package com.elysium.goldclaim;

import com.elysium.goldclaim.mixin.ServerCommandSourceAccessor;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.ToIntFunction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.WorldSavePath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Holiday Drop Championship: scores event kit drops fired by an active /event session, persists totals in the
 * world save, and schedules five drops per session with on-screen countdown titles.
 */
final class ChampionshipService {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/Championship");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static final UUID OWNER = UUID.fromString("3b3c1ca0-9968-4257-9105-cd17dc7843cf");
    static final int DROPS = 5;
    static final long REAL_INTERVAL_MS = 30L * 60_000L;
    static final long TEST_INTERVAL_MS = 30_000L;
    /** A stopped/interrupted/completed session blocks fresh sessions for this long, so one night never exceeds 5 drops. */
    static final long SAME_NIGHT_MS = 12L * 3_600_000L;
    static final String DEFAULT_EVENT_NAME = "Holiday Drop Championship";
    static final String DEFAULT_END_TITLE = "Event Ended!";
    static final String DEFAULT_END_SUBTITLE = "Thank you Everyone!";
    static final TextColor GOLD = TextColor.fromRgb(0xF5B942);
    static final TextColor PURPLE = TextColor.fromRgb(0x8B5CF6);
    static final TextColor LILAC = TextColor.fromRgb(0xC9A7FF);
    static final int[] COUNTDOWN_SECONDS = {300, 60, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1};
    private static final long END_BILLBOARD_DELAY_MS = 4_000L;
    private static final long FINALE_BILLBOARD_DELAY_MS = 10_000L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    // ---- Scoring -------------------------------------------------------------------------------------------

    enum Category {
        LARGE_PLUSHIE(40), RARE_ARTIFACT(15), GANG_SWORD(10), UNCOMMON_ARTIFACT(5),
        BANNER(3), WAYSTONE(3), BOW_STAFF(3), COMMON_ARTIFACT(1);

        final int points;

        Category(int points) {
            this.points = points;
        }
    }

    static final String PLUSHIE = "gangsplushies:plushie";
    static final String WAYSTONE = "waystones:waystone";
    static final Set<String> COMMON_ARTIFACTS = Set.of(
        "artifacts:whoopee_cushion", "artifacts:umbrella", "artifacts:novelty_drinking_hat", "artifacts:cowboy_hat",
        "artifacts:anglers_hat", "artifacts:villager_hat", "artifacts:snorkel", "artifacts:flippers",
        "artifacts:snowshoes", "artifacts:kitty_slippers", "artifacts:running_shoes", "artifacts:aqua_dashers",
        "artifacts:rooted_boots");
    static final Set<String> UNCOMMON_ARTIFACTS = Set.of(
        "artifacts:bunny_hoppers", "artifacts:panic_necklace", "artifacts:night_vision_goggles",
        "artifacts:universal_attractor", "artifacts:antidote_vessel", "artifacts:cross_necklace",
        "artifacts:obsidian_skull", "artifacts:scarf_of_invisibility", "artifacts:chorus_totem",
        "artifacts:charm_of_sinking", "artifacts:digging_claws", "artifacts:steadfast_spikes");
    static final Set<String> RARE_ARTIFACTS = Set.of(
        "artifacts:cloud_in_a_bottle", "artifacts:lucky_scarf", "artifacts:superstitious_hat",
        "artifacts:golden_hook", "artifacts:helium_flamingo", "artifacts:pickaxe_heater");
    static final Set<String> GANG_SWORDS = Set.of(
        "gangshats:sword_skymeteor", "gangshats:sword_tree", "gangshats:sword_vine");
    /** The 12.5% banner pool of gangs:events/reward. */
    static final Set<String> BANNERS = Set.of(
        "bakery:bakery_standard", "beachparty:beachparty_banner", "bloomingnature:bloomingnature_banner",
        "brewery:brewery_banner", "candlelight:candlelight_banner", "herbalbrews:herbalbrews_banner",
        "meadow:meadow_banner", "vinery:vinery_standard", "wildernature:wolf_trapper_banner",
        "wildernature:bunny_stalker_banner", "wildernature:cod_catcher_banner");

    record Reward(String id, boolean large, int count) {}

    static final class Tally {
        final int[] counts = new int[Category.values().length];
        int points;

        int count(Category category) {
            return this.counts[category.ordinal()];
        }

        void add(Category category, int amount) {
            this.counts[category.ordinal()] += amount;
            this.points += category.points * amount;
        }
    }

    /** Returns the scoring category for a rolled item, or null for guaranteed/unscored items (which score 0). */
    static Category categorize(String id, boolean large) {
        if (PLUSHIE.equals(id)) return large ? Category.LARGE_PLUSHIE : null;
        if (RARE_ARTIFACTS.contains(id)) return Category.RARE_ARTIFACT;
        if (UNCOMMON_ARTIFACTS.contains(id)) return Category.UNCOMMON_ARTIFACT;
        if (COMMON_ARTIFACTS.contains(id)) return Category.COMMON_ARTIFACT;
        if (GANG_SWORDS.contains(id)) return Category.GANG_SWORD;
        if (BANNERS.contains(id)) return Category.BANNER;
        if (WAYSTONE.equals(id)) return Category.WAYSTONE;
        return null;
    }

    /** Bow/staff items are scored by provenance (the event_bow_staff collection), not by item id. */
    static Tally score(List<Reward> rewards, int bowStaffItems) {
        Tally tally = new Tally();
        for (Reward reward : rewards) {
            Category category = categorize(reward.id(), reward.large());
            if (category != null) tally.add(category, Math.max(1, reward.count()));
        }
        if (bowStaffItems > 0) tally.add(Category.BOW_STAFF, bowStaffItems);
        return tally;
    }

    static boolean isLargePlushie(NbtCompound nbt) {
        if (nbt == null || !nbt.contains("Plushie")) return false;
        NbtCompound plushie = nbt.getCompound("Plushie");
        return !plushie.getString("ModelId").isEmpty() || plushie.getString("Id").endsWith("_large");
    }

    static Reward reward(ItemStack stack) {
        String id = Registries.ITEM.getId(stack.getItem()).toString();
        return new Reward(id, PLUSHIE.equals(id) && isLargePlushie(stack.getNbt()), stack.getCount());
    }

    // ---- Persistent model ----------------------------------------------------------------------------------

    enum State { RUNNING, STOPPED, INTERRUPTED, COMPLETED }

    static final class Standing {
        String name = "";
        int points;
        int drops;
        int larges;
        int rares;
        int swords;
        int uncommons;
        int banners;
        int waystones;
        int bowStaff;
        int commons;

        void add(Tally tally) {
            this.points += tally.points;
            this.drops++;
            this.larges += tally.count(Category.LARGE_PLUSHIE);
            this.rares += tally.count(Category.RARE_ARTIFACT);
            this.swords += tally.count(Category.GANG_SWORD);
            this.uncommons += tally.count(Category.UNCOMMON_ARTIFACT);
            this.banners += tally.count(Category.BANNER);
            this.waystones += tally.count(Category.WAYSTONE);
            this.bowStaff += tally.count(Category.BOW_STAFF);
            this.commons += tally.count(Category.COMMON_ARTIFACT);
        }
    }

    /** Per-event billboard text. Nothing here is fixed in code except the generic end-billboard defaults. */
    static final class EventConfig {
        String name = DEFAULT_EVENT_NAME;
        String endTitle = DEFAULT_END_TITLE;
        String endSubtitle = DEFAULT_END_SUBTITLE;
        String finaleTitle;
        String finaleSubtitle;
    }

    static final class Session {
        String id;
        State state;
        long startedAt;
        long lastFireAt;
        long nextDueAt;
        long intervalMs;
        int dropsFired;
        boolean finalSession;
        String endTitle;
        String endSubtitle;
    }

    static final class DropRecord {
        String sessionId;
        int drop;
        long firedAt;
        int recipients;
        Map<String, Integer> points = new LinkedHashMap<>();
    }

    static final class Store {
        int version = 1;
        EventConfig event = new EventConfig();
        Map<String, Standing> players = new LinkedHashMap<>();
        Session session;
        List<DropRecord> drops = new ArrayList<>();
    }

    // ---- Pure session state machine ------------------------------------------------------------------------

    enum StartResult { STARTED, ALREADY_RUNNING, RESUME_REQUIRED, COMPLETED_TONIGHT }

    static StartResult start(Store store, long now, long leadInMs, long intervalMs, boolean finalSession,
            String endTitle, String endSubtitle) {
        Session existing = store.session;
        if (existing != null) {
            if (existing.state == State.RUNNING) return StartResult.ALREADY_RUNNING;
            if (now - existing.startedAt < SAME_NIGHT_MS) {
                return existing.dropsFired < DROPS ? StartResult.RESUME_REQUIRED : StartResult.COMPLETED_TONIGHT;
            }
        }
        Session session = new Session();
        session.id = Long.toString(now);
        session.state = State.RUNNING;
        session.startedAt = now;
        session.intervalMs = intervalMs;
        session.nextDueAt = now + Math.max(0L, leadInMs);
        session.finalSession = finalSession;
        session.endTitle = endTitle;
        session.endSubtitle = endSubtitle;
        store.session = session;
        return StartResult.STARTED;
    }

    enum ResumeResult { RESUMED, ALREADY_RUNNING, NOTHING_TO_RESUME }

    static ResumeResult resume(Store store, long now, long leadInMs) {
        Session session = store.session;
        if (session == null || session.state == State.COMPLETED || session.dropsFired >= DROPS) {
            return ResumeResult.NOTHING_TO_RESUME;
        }
        if (session.state == State.RUNNING) return ResumeResult.ALREADY_RUNNING;
        long earliest = now + Math.max(0L, leadInMs);
        session.nextDueAt = session.dropsFired == 0 ? earliest : Math.max(session.lastFireAt + session.intervalMs, earliest);
        session.state = State.RUNNING;
        return ResumeResult.RESUMED;
    }

    static boolean stop(Store store) {
        Session session = store.session;
        if (session == null || session.state != State.RUNNING) return false;
        session.state = State.STOPPED;
        session.nextDueAt = 0L;
        return true;
    }

    /** Never resumes silently: a session still RUNNING in the save file was cut off by a restart. */
    static boolean interruptOnBoot(Store store) {
        Session session = store.session;
        if (session == null || session.state != State.RUNNING) return false;
        session.state = State.INTERRUPTED;
        session.nextDueAt = 0L;
        return true;
    }

    /** Records a fired drop. Returns true when it was the session's last drop. */
    static boolean advance(Session session, long now) {
        session.dropsFired++;
        session.lastFireAt = now;
        if (session.dropsFired >= DROPS) {
            session.state = State.COMPLETED;
            session.nextDueAt = 0L;
            return true;
        }
        session.nextDueAt = now + session.intervalMs;
        return false;
    }

    static long ceilSeconds(long millis) {
        return millis <= 0 ? 0 : (millis + 999L) / 1000L;
    }

    /** Lowest countdown threshold crossed between two whole-second readings, so lag never causes bursts. */
    static String countdownTitle(long previousSeconds, long remainingSeconds) {
        int crossed = Integer.MAX_VALUE;
        for (int threshold : COUNTDOWN_SECONDS) {
            if (remainingSeconds <= threshold && threshold < previousSeconds) crossed = Math.min(crossed, threshold);
        }
        if (crossed == Integer.MAX_VALUE) return null;
        if (crossed == 300) return "Drops In 5 Minutes!";
        if (crossed == 60) return "Drops In 1 Minute!";
        if (crossed == 10) return "Drops in 10!";
        return crossed + "!";
    }

    static List<Map.Entry<String, Standing>> leaderboard(Store store) {
        List<Map.Entry<String, Standing>> entries = new ArrayList<>(store.players.entrySet());
        entries.sort(Comparator.<Map.Entry<String, Standing>>comparingInt(entry -> -entry.getValue().points)
            .thenComparingInt(entry -> -entry.getValue().larges)
            .thenComparingInt(entry -> -entry.getValue().rares)
            .thenComparing(entry -> entry.getValue().name, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    static boolean adminIdentity(boolean consoleOutput, UUID outputPlayer, boolean entityIsOutputPlayer) {
        return consoleOutput || (OWNER.equals(outputPlayer) && entityIsOutputPlayer);
    }

    /**
     * Console (the server itself as command output) or the owner typing the command. Op level is deliberately
     * ignored; /execute as the owner keeps the original executor's output and is therefore denied.
     */
    static boolean isAdmin(ServerCommandSource source) {
        CommandOutput output = ((ServerCommandSourceAccessor) source).goldclaim$getOutput();
        ServerPlayerEntity outputPlayer = output instanceof ServerPlayerEntity player ? player : null;
        return adminIdentity(output == source.getServer(),
            outputPlayer == null ? null : outputPlayer.getUuid(),
            outputPlayer != null && source.getEntity() == outputPlayer);
    }

    // ---- Runtime -------------------------------------------------------------------------------------------

    final class Scope {
        final String label;
        final String file;
        final long intervalMs;
        final boolean test;
        Store store = new Store();
        Path path;
        String loadError;
        long scheduledDue = Long.MIN_VALUE;
        long previousSeconds = Long.MAX_VALUE;

        Scope(String label, String file, long intervalMs, boolean test) {
            this.label = label;
            this.file = file;
            this.intervalMs = intervalMs;
            this.test = test;
        }

        String prefix() {
            return this.test ? "[Championship TEST] " : "[Championship] ";
        }

        String eventName() {
            String name = this.store.event.name == null || this.store.event.name.isBlank()
                ? DEFAULT_EVENT_NAME : this.store.event.name;
            return this.test ? "[TEST] " + name : name;
        }

        boolean save() {
            if (this.path == null) return false;
            try {
                Files.createDirectories(this.path.getParent());
                Path temporary = this.path.resolveSibling(this.path.getFileName() + ".tmp");
                Files.writeString(temporary, GSON.toJson(this.store));
                Files.move(temporary, this.path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                return true;
            } catch (IOException failure) {
                LOGGER.error("Could not save championship {} data to {}", this.label, this.path, failure);
                return false;
            }
        }
    }

    private record Billboard(long at, String title, String subtitle, int fadeIn, int stay, int fadeOut) {}

    private final KitService kitService;
    private final LongSupplier clock;
    final Scope real = new Scope("real", "championship.json", REAL_INTERVAL_MS, false);
    final Scope test = new Scope("test", "test-championship.json", TEST_INTERVAL_MS, true);
    private final List<Billboard> pendingBillboards = new ArrayList<>();
    private final Map<String, Long> resetRequests = new LinkedHashMap<>();

    ChampionshipService(KitService kitService) {
        this(kitService, System::currentTimeMillis);
    }

    ChampionshipService(KitService kitService, LongSupplier clock) {
        this.kitService = kitService;
        this.clock = clock;
    }

    void load(MinecraftServer server) {
        Path directory = server.getSavePath(WorldSavePath.ROOT).resolve("gangs-championship");
        for (Scope scope : new Scope[]{this.real, this.test}) {
            scope.path = directory.resolve(scope.file);
            scope.loadError = null;
            scope.store = new Store();
            scope.scheduledDue = Long.MIN_VALUE;
            if (Files.exists(scope.path)) {
                try {
                    Store loaded = GSON.fromJson(Files.readString(scope.path), Store.class);
                    if (loaded != null) {
                        if (loaded.event == null) loaded.event = new EventConfig();
                        if (loaded.players == null) loaded.players = new LinkedHashMap<>();
                        if (loaded.drops == null) loaded.drops = new ArrayList<>();
                        scope.store = loaded;
                    }
                } catch (IOException | JsonParseException failure) {
                    scope.loadError = failure.getMessage();
                    LOGGER.error("Championship {} data at {} is unreadable; it will not be modified until fixed.",
                        scope.label, scope.path, failure);
                    continue;
                }
            }
            Session session = scope.store.session;
            if (interruptOnBoot(scope.store)) {
                scope.save();
                LOGGER.warn("Championship {} session {} was RUNNING when the server stopped: {}/{} drops fired, last drop {}. "
                    + "It is now INTERRUPTED and will NOT resume automatically; console/owner can run /event {}resume.",
                    scope.label, session.id, session.dropsFired, DROPS,
                    session.lastFireAt == 0 ? "never" : TIME.format(Instant.ofEpochMilli(session.lastFireAt)),
                    scope.test ? "test " : "");
            }
            LOGGER.info("Championship {} loaded from {}: {} player(s), session {}.", scope.label, scope.path,
                scope.store.players.size(), describeSession(scope.store.session));
        }
    }

    void save() {
        for (Scope scope : new Scope[]{this.real, this.test}) {
            // Every mutation saves immediately; never create a file for a scope that was never used.
            if (scope.loadError == null && scope.path != null && Files.exists(scope.path)) scope.save();
        }
    }

    private static String describeSession(Session session) {
        if (session == null) return "none";
        return session.state + " " + session.dropsFired + "/" + DROPS + (session.finalSession ? " (final)" : "");
    }

    void tick(MinecraftServer server) {
        long now = this.clock.getAsLong();
        for (Iterator<Billboard> iterator = this.pendingBillboards.iterator(); iterator.hasNext(); ) {
            Billboard billboard = iterator.next();
            if (billboard.at() <= now) {
                iterator.remove();
                broadcastTitle(server, billboard.title(), billboard.subtitle(), billboard.fadeIn(), billboard.stay(), billboard.fadeOut());
            }
        }
        for (Scope scope : new Scope[]{this.real, this.test}) {
            Session session = scope.store.session;
            if (scope.loadError != null || session == null || session.state != State.RUNNING) continue;
            long remaining = session.nextDueAt - now;
            if (scope.scheduledDue != session.nextDueAt) {
                scope.scheduledDue = session.nextDueAt;
                scope.previousSeconds = ceilSeconds(remaining) + 1;
            }
            if (remaining <= 0) {
                this.fireDrop(server, scope, now);
                continue;
            }
            long seconds = ceilSeconds(remaining);
            if (seconds < scope.previousSeconds) {
                String title = countdownTitle(scope.previousSeconds, seconds);
                scope.previousSeconds = seconds;
                if (title != null) {
                    boolean perSecond = seconds <= 10;
                    broadcastTitle(server, title, this.dropSubtitle(scope, session.dropsFired + 1),
                        perSecond ? 0 : 10, perSecond ? 22 : 60, perSecond ? 4 : 20);
                    LOGGER.info("Championship {} countdown title '{}' for drop {}/{} shown to {} player(s).",
                        scope.label, title, session.dropsFired + 1, DROPS, server.getPlayerManager().getCurrentPlayerCount());
                }
            }
        }
    }

    private String dropSubtitle(Scope scope, int drop) {
        return scope.eventName() + " \u2022 Drop " + drop + "/" + DROPS;
    }

    private void fireDrop(MinecraftServer server, Scope scope, long now) {
        Session session = scope.store.session;
        int drop = session.dropsFired + 1;
        boolean completed = advance(session, now);
        // Committed before any loot is given, so a crash mid-drop can never re-grant this drop on resume.
        scope.save();
        broadcastTitle(server, "Dropping Now!", this.dropSubtitle(scope, drop), 0, 40, 20);
        List<ServerPlayerEntity> players = new ArrayList<>(server.getPlayerManager().getPlayerList());
        DropRecord record = new DropRecord();
        record.sessionId = session.id;
        record.drop = drop;
        record.firedAt = now;
        record.recipients = this.kitService.giveEvent(server.getCommandSource().withSilent(), players, scope.test,
            (player, roll) -> this.record(scope, record, player, roll));
        scope.store.drops.add(record);
        scope.save();
        LOGGER.info("Championship {} drop {}/{} of session {} delivered to {}/{} online player(s); points {}.",
            scope.label, drop, DROPS, session.id, record.recipients, players.size(), record.points);
        String next = completed ? "That was the final drop of this session!"
            : "Next drop in " + formatDuration(session.nextDueAt - now) + ".";
        broadcastChat(server, Text.literal(scope.prefix()).styled(style -> style.withColor(PURPLE))
            .append(Text.literal("Drop " + drop + "/" + DROPS + " delivered to " + record.recipients + " player(s). " + next)
                .styled(style -> style.withColor(GOLD))));
        if (completed) {
            for (Text line : this.topLines(scope, 3)) broadcastChat(server, line);
            this.queueEndBillboards(scope, session, now + END_BILLBOARD_DELAY_MS, true);
            HallOfFame hall = GoldClaimMod.hallOfFame();
            if (!scope.test && hall != null) {
                try {
                    hall.sessionEnd(scope.eventName(), leaderboard(scope.store), session.finalSession);
                } catch (RuntimeException failure) {
                    LOGGER.warn("Could not prepare the Hall of Fame championship announcement.");
                }
            }
        }
    }

    private void record(Scope scope, DropRecord record, ServerPlayerEntity player, KitService.EventRoll roll) {
        List<Reward> rewards = new ArrayList<>();
        for (ItemStack stack : roll.rewards()) rewards.add(reward(stack));
        Tally tally = score(rewards, roll.bowStaffItems());
        Standing standing = scope.store.players.computeIfAbsent(player.getUuidAsString(), key -> new Standing());
        standing.name = player.getGameProfile().getName();
        standing.add(tally);
        record.points.put(standing.name, tally.points);
        int rank = 1;
        for (Map.Entry<String, Standing> entry : leaderboard(scope.store)) {
            if (entry.getValue() == standing) break;
            rank++;
        }
        player.sendMessage(Text.literal(scope.prefix()).styled(style -> style.withColor(PURPLE))
            .append(Text.literal("+" + tally.points + " points this drop").styled(style -> style.withColor(GOLD).withBold(true)))
            .append(Text.literal(" (total " + standing.points + ", rank #" + rank + ")").styled(style -> style.withColor(LILAC))), false);
    }

    private void queueEndBillboards(Scope scope, Session session, long at, boolean completed) {
        EventConfig config = scope.store.event;
        String title = session.endTitle != null ? session.endTitle : config.endTitle;
        String subtitle = session.endSubtitle != null ? session.endSubtitle : config.endSubtitle;
        if (title != null && !title.isBlank()) {
            this.pendingBillboards.add(new Billboard(at, title, subtitle == null ? "" : subtitle, 10, 70, 20));
        }
        if (completed && session.finalSession && config.finaleTitle != null && !config.finaleTitle.isBlank()) {
            this.pendingBillboards.add(new Billboard(at + FINALE_BILLBOARD_DELAY_MS - END_BILLBOARD_DELAY_MS,
                config.finaleTitle, config.finaleSubtitle == null ? "" : config.finaleSubtitle, 10, 100, 30));
        }
    }

    static void broadcastTitle(MinecraftServer server, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        MutableText titleText = Text.literal(title).setStyle(Style.EMPTY.withColor(GOLD).withBold(true));
        MutableText subtitleText = Text.literal(subtitle == null ? "" : subtitle).setStyle(Style.EMPTY.withColor(PURPLE));
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(fadeIn, stay, fadeOut));
            player.networkHandler.sendPacket(new SubtitleS2CPacket(subtitleText));
            player.networkHandler.sendPacket(new TitleS2CPacket(titleText));
        }
        LOGGER.info("Championship billboard '{}' / '{}' shown to {} player(s).", title, subtitle,
            server.getPlayerManager().getCurrentPlayerCount());
    }

    private static void broadcastChat(MinecraftServer server, Text text) {
        server.getPlayerManager().broadcast(text, false);
    }

    void join(ServerPlayerEntity player) {
        long now = this.clock.getAsLong();
        for (Scope scope : new Scope[]{this.real, this.test}) {
            Session session = scope.store.session;
            if (session == null) continue;
            if (session.state == State.RUNNING) {
                player.sendMessage(Text.literal(scope.prefix()).styled(style -> style.withColor(PURPLE))
                    .append(Text.literal(scope.eventName() + " is live! Drops " + session.dropsFired + "/" + DROPS
                        + " done; next drop in " + formatDuration(session.nextDueAt - now)
                        + ". Stay online to catch the remaining " + (DROPS - session.dropsFired) + ".")
                        .styled(style -> style.withColor(GOLD))), false);
            } else if (session.state == State.INTERRUPTED && OWNER.equals(player.getUuid())) {
                player.sendMessage(Text.literal(scope.prefix() + "Session interrupted by a restart after drop "
                    + session.dropsFired + "/" + DROPS + ". Run /event " + (scope.test ? "test " : "")
                    + "resume [lead-in] to continue, or leave it stopped.").styled(style -> style.withColor(GOLD)), false);
            }
        }
    }

    /** Owner-only weekly recap preview: renders the pending recap into chat and never posts or resets anything. */
    static int previewRecap(ServerCommandSource source) {
        HeraldStateStore state = GoldClaimMod.heraldState();
        if (state == null) {
            source.sendError(Text.literal("[Hall of Fame] Herald state is not loaded."));
            return 0;
        }
        long now = System.currentTimeMillis();
        for (String line : recapPreview(state, now)) {
            source.sendFeedback(() -> Text.literal(line), false);
        }
        return 1;
    }

    static List<String> recapPreview(HeraldStateStore state, long now) {
        HeraldStateStore.RecapSnapshot snapshot = state.recapSnapshot(now);
        if (snapshot.empty()) return List.of("[Hall of Fame] Recap preview: empty week, nothing would post.");
        List<String> lines = new java.util.ArrayList<>();
        lines.add("[Hall of Fame] Recap preview (not posted):");
        lines.addAll(HallOfFame.plainText(HallOfFame.recapEmbed(snapshot,
            WeeklyRecap.latestBoundary(now) + java.util.concurrent.TimeUnit.DAYS.toMillis(7))));
        return lines;
    }

    // ---- Commands ------------------------------------------------------------------------------------------

    void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        var previews = CommandManager.literal("test").executes(ctx -> {
            String types = String.join(", ", java.util.Arrays.stream(HallOfFame.Preview.values())
                .map(type -> type.command).toList());
            ctx.getSource().sendFeedback(() -> Text.literal("[Hall of Fame] Preview types: " + types), false);
            return 1;
        });
        for (var type : HallOfFame.Preview.values()) {
            previews.then(CommandManager.literal(type.command).executes(ctx -> {
                HallOfFame hall = GoldClaimMod.hallOfFame();
                if (hall != null) return hall.preview(ctx.getSource(), type);
                ctx.getSource().sendError(Text.literal("[Hall of Fame] Announcements are not running."));
                return 0;
            }));
        }
        dispatcher.register(CommandManager.literal("halloffame").requires(ChampionshipService::isAdmin).then(previews)
            .then(CommandManager.literal("recap").executes(ctx -> previewRecap(ctx.getSource()))));
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("event")
            .executes(ctx -> this.status(ctx.getSource(), this.real))
            .then(CommandManager.literal("status").executes(ctx -> this.status(ctx.getSource(), this.real)))
            .then(CommandManager.literal("leaderboard").executes(ctx -> this.leaderboardCommand(ctx.getSource(), this.real)))
            .then(CommandManager.literal("top").executes(ctx -> this.leaderboardCommand(ctx.getSource(), this.real)));
        this.adminCommands(root, this.real, "leadInMinutes", 60, 60_000L);
        LiteralArgumentBuilder<ServerCommandSource> test = CommandManager.literal("test")
            .then(CommandManager.literal("status").executes(this.admin(ctx -> this.status(ctx.getSource(), this.test))))
            .then(CommandManager.literal("leaderboard").executes(this.admin(ctx -> this.leaderboardCommand(ctx.getSource(), this.test))));
        this.adminCommands(test, this.test, "leadInSeconds", 600, 1_000L);
        dispatcher.register(root.then(test));
    }

    private com.mojang.brigadier.Command<ServerCommandSource> admin(ToIntFunction<CommandContext<ServerCommandSource>> action) {
        return ctx -> {
            ServerCommandSource source = ctx.getSource();
            if (!isAdmin(source)) {
                LOGGER.warn("Denied championship command '{}' from {}.", ctx.getInput(), source.getName());
                source.sendError(Text.literal("[Event] Only the server console or the server owner can use this command."));
                return 0;
            }
            return action.applyAsInt(ctx);
        };
    }

    private void adminCommands(LiteralArgumentBuilder<ServerCommandSource> node, Scope scope, String leadName,
            int maxLead, long leadUnitMs) {
        node.then(CommandManager.literal("start")
                .executes(this.admin(ctx -> this.startCommand(ctx, scope, false, null, leadUnitMs, 0)))
                .then(CommandManager.literal("lead")
                    .then(CommandManager.argument(leadName, IntegerArgumentType.integer(0, maxLead))
                        .executes(this.admin(ctx -> this.startCommand(ctx, scope, false, leadName, leadUnitMs, 0)))
                        .then(this.finalNode(scope, leadName, leadUnitMs))
                        .then(this.titleNode(scope, false, leadName, leadUnitMs))))
                .then(this.finalNode(scope, null, leadUnitMs))
                .then(this.titleNode(scope, false, null, leadUnitMs)))
            .then(CommandManager.literal("stop").executes(this.admin(ctx -> this.stopCommand(ctx.getSource(), scope))))
            .then(CommandManager.literal("resume")
                .executes(this.admin(ctx -> this.resumeCommand(ctx.getSource(), scope, 0L)))
                .then(CommandManager.argument(leadName, IntegerArgumentType.integer(0, maxLead))
                    .executes(this.admin(ctx -> this.resumeCommand(ctx.getSource(), scope,
                        IntegerArgumentType.getInteger(ctx, leadName) * leadUnitMs)))))
            .then(CommandManager.literal("reset")
                .executes(this.admin(ctx -> this.resetCommand(ctx.getSource(), scope, false)))
                .then(CommandManager.literal("confirm").executes(this.admin(ctx -> this.resetCommand(ctx.getSource(), scope, true)))))
            .then(CommandManager.literal("config")
                .executes(this.admin(ctx -> this.showConfig(ctx.getSource(), scope)))
                .then(CommandManager.literal("name")
                    .then(CommandManager.argument("name", StringArgumentType.string())
                        .executes(this.admin(ctx -> this.setConfig(ctx.getSource(), scope, "name",
                            StringArgumentType.getString(ctx, "name"), null)))))
                .then(this.configBillboard(scope, "end", "default"))
                .then(this.configBillboard(scope, "finale", "none")));
    }

    private ArgumentBuilder<ServerCommandSource, ?> finalNode(Scope scope, String leadName, long leadUnitMs) {
        return CommandManager.literal("final")
            .executes(this.admin(ctx -> this.startCommand(ctx, scope, true, leadName, leadUnitMs, 0)))
            .then(this.titleNode(scope, true, leadName, leadUnitMs));
    }

    private ArgumentBuilder<ServerCommandSource, ?> titleNode(Scope scope, boolean finalSession, String leadName, long leadUnitMs) {
        return CommandManager.argument("endTitle", StringArgumentType.string())
            .executes(this.admin(ctx -> this.startCommand(ctx, scope, finalSession, leadName, leadUnitMs, 1)))
            .then(CommandManager.argument("endSubtitle", StringArgumentType.string())
                .executes(this.admin(ctx -> this.startCommand(ctx, scope, finalSession, leadName, leadUnitMs, 2))));
    }

    private ArgumentBuilder<ServerCommandSource, ?> configBillboard(Scope scope, String kind, String clearWord) {
        return CommandManager.literal(kind)
            .then(CommandManager.literal(clearWord)
                .executes(this.admin(ctx -> this.setConfig(ctx.getSource(), scope, kind, null, null))))
            .then(CommandManager.argument("title", StringArgumentType.string())
                .executes(this.admin(ctx -> this.setConfig(ctx.getSource(), scope, kind,
                    StringArgumentType.getString(ctx, "title"), "")))
                .then(CommandManager.argument("subtitle", StringArgumentType.string())
                    .executes(this.admin(ctx -> this.setConfig(ctx.getSource(), scope, kind,
                        StringArgumentType.getString(ctx, "title"), StringArgumentType.getString(ctx, "subtitle"))))));
    }

    private boolean writable(ServerCommandSource source, Scope scope) {
        if (scope.loadError == null) return true;
        source.sendError(Text.literal(scope.prefix() + "Data file " + scope.path + " is unreadable (" + scope.loadError
            + "); fix or move it and restart. Nothing was changed."));
        return false;
    }

    private int startCommand(CommandContext<ServerCommandSource> ctx, Scope scope, boolean finalSession, String leadName,
            long leadUnitMs, int titleArgs) {
        ServerCommandSource source = ctx.getSource();
        if (!this.writable(source, scope)) return 0;
        Scope other = scope == this.real ? this.test : this.real;
        if (other.store.session != null && other.store.session.state == State.RUNNING) {
            source.sendError(Text.literal(scope.prefix() + "The " + other.label + " championship session is running; stop it first."));
            return 0;
        }
        long leadIn = leadName == null ? 0L : IntegerArgumentType.getInteger(ctx, leadName) * leadUnitMs;
        String endTitle = titleArgs >= 1 ? StringArgumentType.getString(ctx, "endTitle") : null;
        String endSubtitle = titleArgs >= 2 ? StringArgumentType.getString(ctx, "endSubtitle") : null;
        long now = this.clock.getAsLong();
        StartResult result = start(scope.store, now, leadIn, scope.intervalMs, finalSession, endTitle, endSubtitle);
        switch (result) {
            case ALREADY_RUNNING -> {
                source.sendError(Text.literal(scope.prefix() + "A session is already running."));
                this.status(source, scope);
                return 0;
            }
            case RESUME_REQUIRED -> {
                source.sendError(Text.literal(scope.prefix() + "Tonight's session (started "
                    + TIME.format(Instant.ofEpochMilli(scope.store.session.startedAt)) + ") is " + scope.store.session.state
                    + " with " + scope.store.session.dropsFired + "/" + DROPS + " drops fired. Use /event "
                    + (scope.test ? "test " : "") + "resume to continue its remaining drops; a new session cannot add extra drops tonight."));
                return 0;
            }
            case COMPLETED_TONIGHT -> {
                source.sendError(Text.literal(scope.prefix() + "Tonight's session already completed all " + DROPS
                    + " drops. A new session can start after " + TIME.format(Instant.ofEpochMilli(
                        scope.store.session.startedAt + SAME_NIGHT_MS)) + "."));
                return 0;
            }
            default -> { }
        }
        boolean saved = scope.save();
        Session session = scope.store.session;
        if (saved) {
            RecordingPipeline.record(new RecordingPipeline.EventStart(scope.eventName(), leadIn), scope.test);
        }
        LOGGER.info("Championship {} session {} started by {} (final={}, lead-in {} ms, interval {} ms, end title {}).",
            scope.label, session.id, source.getName(), finalSession, leadIn, scope.intervalMs,
            endTitle == null ? "<config>" : "'" + endTitle + "'");
        source.sendFeedback(() -> Text.literal(scope.prefix() + "Session started" + (finalSession ? " (FINAL session)" : "")
            + ": " + DROPS + " drops every " + formatDuration(scope.intervalMs) + ", first drop "
            + (leadIn == 0 ? "now" : "in " + formatDuration(leadIn)) + ". Points so far are kept."), false);
        return 1;
    }

    private int stopCommand(ServerCommandSource source, Scope scope) {
        if (!this.writable(source, scope)) return 0;
        if (!stop(scope.store)) {
            source.sendError(Text.literal(scope.prefix() + "No session is running."));
            return 0;
        }
        scope.save();
        Session session = scope.store.session;
        LOGGER.info("Championship {} session {} stopped by {} after {}/{} drops.", scope.label, session.id,
            source.getName(), session.dropsFired, DROPS);
        this.queueEndBillboards(scope, session, this.clock.getAsLong(), false);
        source.sendFeedback(() -> Text.literal(scope.prefix() + "Session stopped after " + session.dropsFired + "/" + DROPS
            + " drops. Remaining drops cancelled; all points kept."), false);
        return 1;
    }

    private int resumeCommand(ServerCommandSource source, Scope scope, long leadIn) {
        if (!this.writable(source, scope)) return 0;
        Scope other = scope == this.real ? this.test : this.real;
        if (other.store.session != null && other.store.session.state == State.RUNNING) {
            source.sendError(Text.literal(scope.prefix() + "The " + other.label + " championship session is running; stop it first."));
            return 0;
        }
        ResumeResult result = resume(scope.store, this.clock.getAsLong(), leadIn);
        if (result != ResumeResult.RESUMED) {
            source.sendError(Text.literal(scope.prefix() + (result == ResumeResult.ALREADY_RUNNING
                ? "The session is already running." : "There is no stopped or interrupted session with drops remaining.")));
            return 0;
        }
        scope.save();
        Session session = scope.store.session;
        long wait = session.nextDueAt - this.clock.getAsLong();
        LOGGER.info("Championship {} session {} resumed by {} at {}/{} drops.", scope.label, session.id, source.getName(),
            session.dropsFired, DROPS);
        source.sendFeedback(() -> Text.literal(scope.prefix() + "Session resumed: " + (DROPS - session.dropsFired)
            + " drop(s) remaining, next " + (wait <= 0 ? "now" : "in " + formatDuration(wait)) + "."), false);
        return 1;
    }

    private int resetCommand(ServerCommandSource source, Scope scope, boolean confirm) {
        if (!this.writable(source, scope)) return 0;
        String key = scope.label + ":" + source.getName();
        long now = this.clock.getAsLong();
        if (!confirm) {
            this.resetRequests.put(key, now);
            source.sendFeedback(() -> Text.literal(scope.prefix() + "This permanently clears " + scope.store.players.size()
                + " player total(s) and the session history (event billboard config is kept). Run /event "
                + (scope.test ? "test " : "") + "reset confirm within 60 seconds."), false);
            return 1;
        }
        Long requested = this.resetRequests.remove(key);
        if (requested == null || now - requested > 60_000L) {
            source.sendError(Text.literal(scope.prefix() + "Run /event " + (scope.test ? "test " : "") + "reset first, then confirm within 60 seconds."));
            return 0;
        }
        if (scope.store.session != null && scope.store.session.state == State.RUNNING) {
            source.sendError(Text.literal(scope.prefix() + "Stop the running session before resetting."));
            return 0;
        }
        try {
            if (Files.exists(scope.path)) {
                Files.copy(scope.path, scope.path.resolveSibling(scope.file.replace(".json", "") + "-reset-" + now + ".json"));
            }
        } catch (IOException failure) {
            LOGGER.error("Could not back up championship {} data before reset; reset aborted.", scope.label, failure);
            source.sendError(Text.literal(scope.prefix() + "Backup before reset failed; nothing was reset."));
            return 0;
        }
        EventConfig config = scope.store.event;
        scope.store = new Store();
        scope.store.event = config;
        scope.scheduledDue = Long.MIN_VALUE;
        scope.save();
        LOGGER.warn("Championship {} totals reset by {} (backup kept beside {}).", scope.label, source.getName(), scope.path);
        source.sendFeedback(() -> Text.literal(scope.prefix() + "Championship totals reset (backup saved)."), false);
        return 1;
    }

    private int showConfig(ServerCommandSource source, Scope scope) {
        EventConfig config = scope.store.event;
        source.sendFeedback(() -> Text.literal(scope.prefix() + "Event name: \"" + config.name + "\"; end billboard: \""
            + config.endTitle + "\" / \"" + config.endSubtitle + "\"; finale billboard: "
            + (config.finaleTitle == null ? "none" : "\"" + config.finaleTitle + "\" / \"" + config.finaleSubtitle + "\"")), false);
        return 1;
    }

    private int setConfig(ServerCommandSource source, Scope scope, String kind, String title, String subtitle) {
        if (!this.writable(source, scope)) return 0;
        EventConfig config = scope.store.event;
        switch (kind) {
            case "name" -> config.name = title;
            case "end" -> {
                config.endTitle = title == null ? DEFAULT_END_TITLE : title;
                config.endSubtitle = title == null ? DEFAULT_END_SUBTITLE : subtitle;
            }
            default -> {
                config.finaleTitle = title;
                config.finaleSubtitle = title == null ? null : subtitle;
            }
        }
        scope.save();
        LOGGER.info("Championship {} config '{}' set by {} to '{}' / '{}'.", scope.label, kind, source.getName(), title, subtitle);
        return this.showConfig(source, scope);
    }

    private int status(ServerCommandSource source, Scope scope) {
        Session session = scope.store.session;
        long now = this.clock.getAsLong();
        List<Text> lines = new ArrayList<>();
        lines.add(Text.literal(scope.prefix()).styled(style -> style.withColor(PURPLE))
            .append(Text.literal(scope.eventName()).styled(style -> style.withColor(GOLD).withBold(true))));
        if (scope.loadError != null) {
            lines.add(Text.literal("Data file is unreadable; an admin must check the server log.").styled(style -> style.withColor(LILAC)));
        } else if (session == null) {
            lines.add(Text.literal("No session has been started.").styled(style -> style.withColor(LILAC)));
        } else {
            String detail = switch (session.state) {
                case RUNNING -> "Next drop in " + formatDuration(session.nextDueAt - now) + ".";
                case INTERRUPTED -> "Interrupted by a server restart; waiting for console/owner to resume.";
                case STOPPED -> "Stopped; remaining drops cancelled.";
                case COMPLETED -> "All drops complete.";
            };
            lines.add(Text.literal(session.state + (session.finalSession ? " (final session)" : "") + " \u2022 Drops "
                + session.dropsFired + "/" + DROPS + " done, " + (DROPS - session.dropsFired) + " remaining. " + detail)
                .styled(style -> style.withColor(LILAC)));
        }
        lines.addAll(this.topLines(scope, 3));
        for (Text line : lines) source.sendFeedback(() -> line, false);
        return 1;
    }

    private int leaderboardCommand(ServerCommandSource source, Scope scope) {
        List<Map.Entry<String, Standing>> board = leaderboard(scope.store);
        source.sendFeedback(() -> Text.literal(scope.prefix()).styled(style -> style.withColor(PURPLE))
            .append(Text.literal(scope.eventName() + " leaderboard").styled(style -> style.withColor(GOLD).withBold(true))), false);
        for (Text line : this.topLines(scope, 10)) source.sendFeedback(() -> line, false);
        ServerPlayerEntity viewer = source.getPlayer();
        if (viewer != null) {
            for (int index = 10; index < board.size(); index++) {
                if (board.get(index).getKey().equals(viewer.getUuidAsString())) {
                    Text line = formatStanding(index + 1, board.get(index).getValue());
                    source.sendFeedback(() -> line, false);
                }
            }
        }
        return board.size();
    }

    private List<Text> topLines(Scope scope, int limit) {
        List<Map.Entry<String, Standing>> board = leaderboard(scope.store);
        List<Text> lines = new ArrayList<>();
        if (board.isEmpty()) {
            lines.add(Text.literal("No points scored yet.").styled(style -> style.withColor(LILAC)));
        }
        for (int index = 0; index < Math.min(limit, board.size()); index++) {
            lines.add(formatStanding(index + 1, board.get(index).getValue()));
        }
        return lines;
    }

    private static Text formatStanding(int rank, Standing standing) {
        return Text.literal("#" + rank + " ").styled(style -> style.withColor(PURPLE).withBold(true))
            .append(Text.literal(standing.name).styled(style -> style.withColor(GOLD).withBold(false)))
            .append(Text.literal(" \u2014 " + standing.points + " pts (larges " + standing.larges + ", rares "
                + standing.rares + ")").styled(style -> style.withColor(LILAC).withBold(false)));
    }

    static String formatDuration(long millis) {
        long seconds = ceilSeconds(Math.max(0L, millis));
        long hours = seconds / 3600;
        long minutes = seconds % 3600 / 60;
        long rest = seconds % 60;
        return hours > 0 ? String.format("%d:%02d:%02d", hours, minutes, rest) : String.format("%d:%02d", minutes, rest);
    }
}
