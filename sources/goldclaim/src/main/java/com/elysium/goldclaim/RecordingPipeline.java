package com.elysium.goldclaim;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class RecordingPipeline {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/Recording");
    private static final CollectionUnlockNotice NOTICES = new CollectionUnlockNotice();

    enum RewardSource { KIT, EVENT, MIMIC_ROLL }

    sealed interface Event permits Rewards, Neon, Boss, LogBoss, EventStart, PlayerJoin, PlayerLeave, KitClaim, Pickup {}

    record Rewards(ServerPlayerEntity player, RewardSource source, List<ItemStack> items) implements Event {}
    record Neon(ServerPlayerEntity player, Identifier item) implements Event {}
    record Boss(ServerPlayerEntity player, String id, String name, List<String> assists) implements Event {}
    record LogBoss(ServerPlayerEntity player, String id) implements Event {}
    record EventStart(String name, long leadMillis) implements Event {}
    record PlayerJoin(ServerPlayerEntity player, boolean firstJoin, long now) implements Event {}
    record PlayerLeave(ServerPlayerEntity player, long now) implements Event {}
    record KitClaim(ServerPlayerEntity player, int kitIndex, long now) implements Event {}
    record Pickup(ServerPlayerEntity player, ItemStack stack) implements Event {}

    private RecordingPipeline() {}

    static void record(Event event, boolean test) {
        dispatch(event, test, HallOfFame.testScope(), RecordingPipeline::consume);
    }

    static void dispatch(Event event, boolean test, boolean testRun, Consumer<Event> consumer) {
        if (!test && !testRun) consumer.accept(event);
    }

    private static void consume(Event event) {
        HallOfFame herald = GoldClaimMod.hallOfFame();
        HeraldStateStore state = GoldClaimMod.heraldState();
        try {
            if (event instanceof PlayerJoin join) {
                if (state == null) return;
                UUID uuid = join.player().getUuid();
                String name = join.player().getGameProfile().getName();
                boolean newPlayer = join.firstJoin() && !state.seen(uuid);
                CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
                seedBossHistory(state, catalog, uuid, BossHallOfFame.kills(join.player()));
                // Entries lit from history are past progress, so their thresholds are baselined, never announced.
                seedCollectionMilestones(state, catalog, uuid);
                HeraldStateStore.Welcome welcome = state.join(uuid, join.firstJoin(), join.now());
                if (newPlayer) state.recapNewPlayer(uuid, name);
                state.sessionStart(uuid, name, join.now());
                if (herald != null && welcome == HeraldStateStore.Welcome.FIRST) {
                    herald.priority(HallOfFame.welcomeEmbed(uuid, name, false),
                        delivered -> state.welcomeDelivered(uuid, delivered));
                } else if (herald != null && welcome == HeraldStateStore.Welcome.RETURNING) {
                    herald.priority(HallOfFame.welcomeEmbed(uuid, name, true),
                        delivered -> state.returnWelcomeDelivered(uuid, delivered));
                }
                joinMilestones(state, herald);
            } else if (event instanceof PlayerLeave leave) {
                if (state != null) {
                    state.lastSeen(leave.player().getUuid(), leave.now());
                    state.sessionEnd(leave.player().getUuid(), leave.now());
                }
            } else if (event instanceof KitClaim claim) {
                if (state == null) return;
                state.recordKitClaim(claim.player().getUuid(),
                    KitService.key(claim.kitIndex()));
                if (claim.kitIndex() < 3) {
                    long week = Math.floorDiv(claim.now(), 7L * 24 * 60 * 60 * 1000);
                    HeraldStateStore.KitStreak streak = state.claimWeeklyKit(claim.player().getUuid(), week);
                    if (PlayerMilestones.kitStreak(streak.length())) {
                        String milestone = PlayerMilestones.kitStreakKey(streak.id(), streak.length());
                        if (state.markPlayerMilestone(claim.player().getUuid(), milestone)) {
                            boolean queued = herald != null && herald.priority(
                                HallOfFame.kitStreakEmbed(claim.player().getUuid(),
                                    claim.player().getGameProfile().getName(), streak.length()),
                                delivered -> {
                                    if (!delivered) state.unmarkPlayerMilestone(claim.player().getUuid(), milestone);
                                });
                            if (!queued) state.unmarkPlayerMilestone(claim.player().getUuid(), milestone);
                        }
                    }
                }
            } else if (event instanceof Boss boss) {
                boolean first = BossHallOfFame.history(boss.player()).record(boss.player().getUuid(), boss.id());
                if (state != null) {
                    if (!boss.player().getAbilities().creativeMode) {
                        CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
                        if (recordBoss(state, catalog, boss.player().getUuid(), boss.id())) {
                            notice(boss.player().getUuid(), catalog.get(CollectionCatalog.BOSSES,
                                BossHallOfFame.entryId(boss.id())));
                            milestones(state, catalog, herald, boss.player());
                        }
                        state.recapBossKill(boss.player().getUuid(), boss.player().getGameProfile().getName());
                    }
                    state.recordCounter("bossKills", 1);
                }
                if (herald != null) herald.boss(boss.player(), boss.name(), first, boss.assists());
            } else if (event instanceof LogBoss boss) {
                if (state != null && !boss.player().getAbilities().creativeMode) {
                    CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
                    if (recordBoss(state, catalog, boss.player().getUuid(), boss.id())) {
                        notice(boss.player().getUuid(), catalog.get(CollectionCatalog.BOSSES, boss.id()));
                        milestones(state, catalog, herald, boss.player());
                    }
                }
            } else if (event instanceof Pickup pickup) {
                if (state != null && recordCollection(pickup.player(), pickup.stack(), state)) {
                    milestones(state, GoldClaimMod.collectionCatalog(), herald, pickup.player());
                }
            } else if (event instanceof Rewards rewards) {
                boolean eligible = CollectionCredit.eligible(rewards.player().getAbilities().creativeMode,
                    GoldClaimMod.isPvpWorld(rewards.player().getServerWorld()));
                if (rewards.source() != RewardSource.MIMIC_ROLL && state != null && eligible) {
                    boolean credited = false;
                    for (ItemStack stack : rewards.items()) credited |= recordCollection(rewards.player(), stack, state);
                    // One evaluation per reward batch, so a single kit never splits its milestones across posts.
                    if (credited) milestones(state, GoldClaimMod.collectionCatalog(), herald, rewards.player());
                }
                if (state != null && !rewards.player().getAbilities().creativeMode
                        && !GoldClaimMod.isTestingWorld(rewards.player().getServerWorld())) {
                    recapPulls(state, rewards.player(), rewards.items());
                }
                if (herald != null) herald.pull(rewards.player(), rewards.items());
            } else if (event instanceof Neon neon) {
                if (state != null && !neon.player().getAbilities().creativeMode) {
                    String id = neon.item().toString();
                    CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
                    CollectionCatalog.Entry entry = catalog == null ? null : catalog.get(CollectionCatalog.NEONS, id);
                    if (entry != null && credit(state, NOTICES, neon.player().getUuid(), entry)) {
                        state.recordCounter("neonSigns", 1);
                        milestones(state, catalog, herald, neon.player());
                    }
                    state.recordCounter("neonFinds", 1);
                    state.recapPull(neon.player().getUuid(), neon.player().getGameProfile().getName(),
                        HallOfFame.RECAP_NEON, RareRotation.name(neon.item()));
                }
                if (herald != null) herald.neon(neon.player(), RareRotation.name(neon.item()));
            } else if (herald != null) {
                if (event instanceof EventStart start) {
                    herald.eventStart(start.name(), start.leadMillis());
                }
            }
        } catch (RuntimeException failure) {
            LOGGER.error("Could not process {} after gameplay completed.", event.getClass().getSimpleName(), failure);
        }
    }

    // Hall of Fame kill ids map to their log entry (Gaia "/hard" -> Gaia, "brutalbosses/<type>" -> that boss type).
    static boolean recordBoss(HeraldStateStore state, UUID player, String bossId) {
        return recordBoss(state, GoldClaimMod.collectionCatalog(), player, bossId);
    }

    static boolean recordBoss(HeraldStateStore state, CollectionCatalog catalog, UUID player, String bossId) {
        String id = BossHallOfFame.entryId(bossId);
        return catalog != null && catalog.get(CollectionCatalog.BOSSES, id) != null
            && state.recordCollection(player, CollectionCatalog.BOSSES, id);
    }

    /**
     * Lights boss entries from Hall of Fame kills that predate the entry, once per entry and player, without a
     * notice. History also holds creative kills, so replaying it on every join would let them light entries later.
     */
    static void seedBossHistory(HeraldStateStore state, CollectionCatalog catalog, UUID player, List<String> kills) {
        if (catalog == null) return;
        Set<String> killed = new HashSet<>();
        for (String kill : kills) killed.add(BossHallOfFame.entryId(kill));
        for (CollectionCatalog.Entry boss : catalog.entries(CollectionCatalog.BOSSES)) {
            if (state.markBossHistorySeeded(player, boss.id()) && killed.contains(boss.id())) {
                state.recordCollection(player, CollectionCatalog.BOSSES, boss.id());
            }
        }
    }

    /** Lights an entry for live play; only a genuinely new entry queues the player's private notice. */
    static boolean credit(HeraldStateStore state, CollectionUnlockNotice notices, UUID player,
            CollectionCatalog.Entry entry) {
        if (entry == null || !state.recordCollection(player, entry.category(), entry.id())) return false;
        notices.add(player, entry.name());
        return true;
    }

    private static void notice(UUID player, CollectionCatalog.Entry entry) {
        if (entry != null) NOTICES.add(player, entry.name());
    }

    /** Sends each player's combined notice for this tick; called once per server tick. */
    static void flushNotices(MinecraftServer server) {
        for (Map.Entry<UUID, String> notice : NOTICES.drain().entrySet()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(notice.getKey());
            if (player != null) player.sendMessage(Text.literal(notice.getValue()).formatted(Formatting.GOLD), false);
        }
    }

    private static boolean recordCollection(ServerPlayerEntity player, ItemStack stack, HeraldStateStore state) {
        CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
        if (catalog == null || stack == null || stack.isEmpty()) return false;
        CollectionCatalog.Entry entry = CollectionCredit.entry(stack, catalog);
        if (!credit(state, NOTICES, player.getUuid(), entry)) return false;
        if (CollectionCatalog.LARGE_PLUSHIES.equals(entry.category())) {
            state.recordCounter("largePlushies", 1);
        } else if (CollectionCatalog.NEONS.equals(entry.category())) {
            state.recordCounter("neonSigns", 1);
        }
        return true;
    }

    private static void recapPulls(HeraldStateStore state, ServerPlayerEntity player, List<ItemStack> items) {
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty()) continue;
            var reward = ChampionshipService.reward(stack);
            var category = ChampionshipService.categorize(reward.id(), reward.large());
            if (category == ChampionshipService.Category.LARGE_PLUSHIE
                    || category == ChampionshipService.Category.RARE_ARTIFACT) {
                state.recapPull(player.getUuid(), player.getGameProfile().getName(), category.name(),
                    HallOfFame.itemName(reward, stack));
            }
        }
    }

    /** Announces collection milestones newly reached through live survival play. */
    static void milestones(HeraldStateStore state, CollectionCatalog catalog, HallOfFame herald,
            ServerPlayerEntity player) {
        if (state == null || catalog == null || player.getAbilities().creativeMode) return;
        announce(state, herald == null ? null : herald::priority, player.getUuid(),
            player.getGameProfile().getName(), PlayerMilestones.collection(state.collection(player.getUuid()), catalog));
    }

    /** Re-checks collection milestones after a live unlock outside the pipeline (wardrobe unlocks on log open). */
    static void evaluateMilestones(ServerPlayerEntity player) {
        if (HallOfFame.testScope()) return;
        milestones(GoldClaimMod.heraldState(), GoldClaimMod.collectionCatalog(), GoldClaimMod.hallOfFame(), player);
    }

    /**
     * Marks every met milestone not yet fired and posts them as one embed; returns the newly fired texts. A post
     * that is not delivered re-opens its milestones so a later unlock retries them.
     */
    static List<String> announce(HeraldStateStore state, WeeklyRecap.Poster poster, UUID player, String name,
            List<PlayerMilestones.Milestone> met) {
        List<PlayerMilestones.Milestone> fresh = met.stream()
            .filter(milestone -> state.markPlayerMilestone(player, milestone.key())).toList();
        if (fresh.isEmpty()) return List.of();
        Runnable reopen = () -> fresh.forEach(milestone -> state.unmarkPlayerMilestone(player, milestone.key()));
        List<String> texts = fresh.stream().map(PlayerMilestones.Milestone::text).toList();
        boolean queued = poster != null && poster.post(HallOfFame.milestoneEmbed(player, name, texts),
            delivered -> {
                if (!delivered) reopen.run();
            });
        if (!queued) reopen.run();
        return texts;
    }

    /** Silently baselines collection milestones already met, so past progress never posts. */
    static void seedCollectionMilestones(HeraldStateStore state, CollectionCatalog catalog, UUID player) {
        if (catalog == null) return;
        state.seedPlayerMilestones(player, PlayerMilestones.collection(state.collection(player), catalog).stream()
            .map(PlayerMilestones.Milestone::key).toList());
    }

    /** One-time deploy baseline for every player already on record: collection and current kit streak. */
    static void seedExistingMilestones(HeraldStateStore state, CollectionCatalog catalog) {
        if (state == null || catalog == null || !state.markMilestonesSeeded()) return;
        for (UUID player : state.playerIds()) {
            seedCollectionMilestones(state, catalog, player);
            HeraldStateStore.KitStreak streak = state.kitStreak(player);
            state.seedPlayerMilestones(player, PlayerMilestones.kitStreakKeys(streak.id(), streak.length()));
        }
    }

    /** Playtime from the vanilla play-time statistic; the first check per player baselines silently. */
    static void playtime(HeraldStateStore state, WeeklyRecap.Poster poster, UUID player, String name, long ticks,
            boolean announceable) {
        if (state == null) return;
        List<PlayerMilestones.Milestone> met = PlayerMilestones.playtime(ticks);
        if (state.markPlaytimeSeeded(player)) {
            state.seedPlayerMilestones(player, met.stream().map(PlayerMilestones.Milestone::key).toList());
            return;
        }
        if (announceable) announce(state, poster, player, name, met);
    }

    /** Server-wide players-joined milestone: one Herald post per 50 unique players joined. */
    static void joinMilestones(HeraldStateStore state, HallOfFame herald) {
        if (herald == null) return;
        for (int threshold : state.reachJoinMilestones()) {
            boolean queued = herald.priority(
                HallOfFame.serverMilestoneEmbed(HeraldStateStore.PLAYERS_JOINED, threshold),
                delivered -> {
                    if (!delivered) state.joinMilestoneUndelivered(threshold);
                });
            if (!queued) state.joinMilestoneUndelivered(threshold);
        }
    }
}
