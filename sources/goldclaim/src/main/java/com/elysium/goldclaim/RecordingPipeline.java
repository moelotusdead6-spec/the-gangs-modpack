package com.elysium.goldclaim;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class RecordingPipeline {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/Recording");

    enum RewardSource { KIT, EVENT, MIMIC_ROLL }

    sealed interface Event permits Rewards, Neon, Boss, EventStart, PlayerJoin, PlayerLeave, KitClaim, Pickup {}

    record Rewards(ServerPlayerEntity player, RewardSource source, List<ItemStack> items) implements Event {}
    record Neon(ServerPlayerEntity player, Identifier item) implements Event {}
    record Boss(ServerPlayerEntity player, String id, String name, List<String> assists) implements Event {}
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
                for (String boss : BossHallOfFame.kills(join.player())) {
                    recordBoss(state, join.player().getUuid(), boss);
                }
                HeraldStateStore.Welcome welcome = state.join(join.player().getUuid(), join.firstJoin(), join.now());
                if (herald != null && welcome == HeraldStateStore.Welcome.FIRST) {
                    herald.priority(HallOfFame.welcomeEmbed(join.player().getUuid(),
                        join.player().getGameProfile().getName(), false),
                        delivered -> state.welcomeDelivered(join.player().getUuid(), delivered));
                } else if (herald != null && welcome == HeraldStateStore.Welcome.RETURNING) {
                    herald.priority(HallOfFame.welcomeEmbed(join.player().getUuid(),
                        join.player().getGameProfile().getName(), true),
                        delivered -> state.returnWelcomeDelivered(join.player().getUuid(), delivered));
                }
            } else if (event instanceof PlayerLeave leave) {
                if (state != null) state.lastSeen(leave.player().getUuid(), leave.now());
            } else if (event instanceof KitClaim claim) {
                if (state == null) return;
                state.recordKitClaim(claim.player().getUuid(),
                    KitService.key(claim.kitIndex()));
                if (claim.kitIndex() < 3) {
                    long week = Math.floorDiv(claim.now(), 7L * 24 * 60 * 60 * 1000);
                    HeraldStateStore.KitStreak streak = state.claimWeeklyKit(claim.player().getUuid(), week);
                    if (streak.length() >= 4 && streak.length() % 4 == 0) {
                        String milestone = "kit-streak:" + streak.id() + ":" + streak.length();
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
                        recordBoss(state, boss.player().getUuid(), boss.id());
                    }
                    state.recordCounter("bossKills", 1);
                    serverMilestones(state, herald, "boss kills", state.counter("bossKills"), 10, 50, 100, 500, 1000);
                }
                if (herald != null) herald.boss(boss.player(), boss.name(), first, boss.assists());
            } else if (event instanceof Pickup pickup) {
                if (state != null) recordCollection(pickup.player(), pickup.stack(), state);
            } else if (event instanceof Rewards rewards) {
                if (rewards.source() != RewardSource.MIMIC_ROLL && state != null) {
                    for (ItemStack stack : rewards.items()) recordCollection(rewards.player(), stack, state);
                }
                if (herald != null) herald.pull(rewards.player(), rewards.items());
            } else if (event instanceof Neon neon) {
                if (state != null) {
                    String id = neon.item().toString();
                    CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
                    if (catalog != null && catalog.get(CollectionCatalog.NEONS, id) != null
                            && state.recordCollection(neon.player().getUuid(), CollectionCatalog.NEONS, id)) {
                        state.recordCounter("neonSigns", 1);
                        serverMilestones(state, herald, "neon signs", state.counter("neonSigns"), 5, 10, 25);
                    }
                    state.recordCounter("neonFinds", 1);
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

    // Gaia's hard mode is recorded as "<id>/hard" in the Hall of Fame; either kill lights the Gaia entry.
    static boolean recordBoss(HeraldStateStore state, UUID player, String bossId) {
        String id = bossId.endsWith("/hard") ? bossId.substring(0, bossId.length() - "/hard".length()) : bossId;
        CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
        return catalog != null && catalog.get(CollectionCatalog.BOSSES, id) != null
            && state.recordCollection(player, CollectionCatalog.BOSSES, id);
    }

    private static void recordCollection(ServerPlayerEntity player, ItemStack stack, HeraldStateStore state) {
        CollectionCatalog catalog = GoldClaimMod.collectionCatalog();
        if (catalog == null || stack == null || stack.isEmpty()) return;
        CollectionCatalog.Entry entry = CollectionCredit.entry(stack, catalog);
        if (entry == null || !state.recordCollection(player.getUuid(), entry.category(), entry.id())) return;
        HallOfFame herald = GoldClaimMod.hallOfFame();
        if (CollectionCatalog.LARGE_PLUSHIES.equals(entry.category())) {
            state.recordCounter("largePlushies", 1);
            serverMilestones(state, herald, "large plushies collected",
                state.counter("largePlushies"), 5, 10, 25);
        } else if (CollectionCatalog.NEONS.equals(entry.category())) {
            state.recordCounter("neonSigns", 1);
            serverMilestones(state, herald, "neon signs", state.counter("neonSigns"), 5, 10, 25);
        }
    }

    private static void serverMilestones(HeraldStateStore state, HallOfFame herald,
            String name, int count, int... thresholds) {
        if (herald == null) return;
        for (int threshold : thresholds) {
            if (count < threshold || !state.markServerMilestone(name, threshold)) continue;
            boolean queued = herald.priority(HallOfFame.serverMilestoneEmbed(name, threshold),
                delivered -> {
                    if (!delivered) state.unmarkServerMilestone(name);
                });
            if (!queued) state.unmarkServerMilestone(name);
        }
    }
}
