package com.elysium.goldclaim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.Node;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.Registries;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class KitService {
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/Kits");
    static final long CYCLE_SECONDS = 30L * 86400L;
    private static final String[] KEYS = {"w1", "w2", "w3", "m"};
    private static final String[] TABLES = {"weekly_1", "weekly_2", "weekly_3", "monthly"};
    static final Identifier EVENT_TABLE = new Identifier("gangs", "events/reward");
    static final String[] EVENT_COLLECTIONS = {"event_bow_staff", "event_trinket_gem_totem"};
    private static final int EVENT_GEMS = 35;
    private static final String EVENT_GEM_REASON = "EVENT";
    // Fresh OS-backed seed per roll so no two players (or reloads) ever share a world-seeded loot sequence.
    private static final SecureRandom RANDOM = new SecureRandom();

    static String key(int kit) {
        return KEYS[kit];
    }
    private final Map<UUID, Integer> permissionStates = new HashMap<>();
    private final Map<String, UUID> knownPlayers = new HashMap<>();
    private final Map<UUID, String> knownNames = new HashMap<>();
    private JsonObject collections;
    private List<String> sweep = List.of();
    private int sweepIndex;

    static long cycleStart(long start, long now) {
        if (start <= 0 || start > now) {
            return now;
        }
        return start + ((now - start) / CYCLE_SECONDS) * CYCLE_SECONDS;
    }

    static boolean eligible(int kit, long elapsed, boolean claimed) {
        return !claimed && elapsed >= kit * 7L * 86400L;
    }

    static boolean available(int kit, long previous, long now, boolean claimed) {
        long start = cycleStart(previous, now);
        return eligible(kit, now - start, start == previous && claimed);
    }

    record KitStatus(boolean available, long remainingSeconds) {}

    static KitStatus kitStatus(int kit, long previous, long now, boolean claimed) {
        long start = cycleStart(previous, now);
        boolean available = available(kit, previous, now, claimed);
        long remaining = secondsUntilReady(kit, now - start, start == previous && claimed);
        return new KitStatus(available, remaining);
    }

    KitStatus[] availability(MinecraftServer server, UUID uuid) {
        String name = this.knownNames.get(uuid);
        if (name == null) {
            return null;
        }
        ServerScoreboard scoreboard = server.getScoreboard();
        long now = System.currentTimeMillis() / 1000L;
        long previous = score(scoreboard, name, "gangs_cycle_start");
        KitStatus[] result = new KitStatus[KEYS.length];
        for (int kit = 0; kit < KEYS.length; kit++) {
            result[kit] = kitStatus(kit, previous, now, score(scoreboard, name, "gangs_claimed_" + KEYS[kit]) != 0);
        }
        return result;
    }

    /** Seconds until the kit can be claimed; claimed kits unlock again at the same offset of the next cycle. */
    static long secondsUntilReady(int kit, long elapsed, boolean claimed) {
        long unlock = kit * 7L * 86400L;
        return claimed ? CYCLE_SECONDS - elapsed + unlock : Math.max(0L, unlock - elapsed);
    }

    static String readyStatus(int kit, long elapsed, boolean claimed) {
        long remaining = secondsUntilReady(kit, elapsed, claimed);
        if (claimed) {
            return "Claimed - next in " + formatDuration(remaining);
        }
        return remaining == 0 ? "Ready to claim!" : "Ready in " + formatDuration(remaining);
    }

    static String formatDuration(long seconds) {
        long minutes = Math.max(1L, (seconds + 59L) / 60L);
        long days = minutes / 1440L;
        long hours = minutes % 1440L / 60L;
        long mins = minutes % 60L;
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        return hours > 0 ? hours + "h " + mins + "m" : mins + "m";
    }

    static int kitIndex(String key) {
        for (int kit = 0; kit < KEYS.length; kit++) {
            if (KEYS[kit].equals(key)) {
                return kit;
            }
        }
        return -1;
    }

    /** Read-only view of {@link #reconcile}; never writes scores so menu rendering cannot reset a cycle. */
    String readyStatus(MinecraftServer server, String name, int kit) {
        ServerScoreboard scoreboard = server.getScoreboard();
        long now = System.currentTimeMillis() / 1000L;
        long previous = score(scoreboard, name, "gangs_cycle_start");
        long start = cycleStart(previous, now);
        boolean claimed = start == previous && score(scoreboard, name, "gangs_claimed_" + KEYS[kit]) != 0;
        return readyStatus(kit, now - start, claimed);
    }

    private static int score(ServerScoreboard scoreboard, String name, String objectiveName) {
        ScoreboardObjective objective = scoreboard.getNullableObjective(objectiveName);
        return objective != null && scoreboard.playerHasObjective(name, objective)
            ? scoreboard.getPlayerScore(name, objective).getScore() : 0;
    }

    public void initialize(MinecraftServer server) {
        this.permissionStates.clear();
        this.knownNames.clear();
        this.reloadCollections();
        for (String key : KEYS) {
            objective(server.getScoreboard(), "gangs_claimed_" + key);
            objective(server.getScoreboard(), "gangs_perm_" + key);
        }
        objective(server.getScoreboard(), "gangs_cycle_start");
        if (Files.exists(Path.of("usercache.json"))) {
            try (var reader = Files.newBufferedReader(Path.of("usercache.json"))) {
                for (JsonElement entry : JsonParser.parseReader(reader).getAsJsonArray()) {
                    JsonObject player = entry.getAsJsonObject();
                    this.knownPlayers.put(player.get("name").getAsString(), UUID.fromString(player.get("uuid").getAsString()));
                    this.knownNames.putIfAbsent(UUID.fromString(player.get("uuid").getAsString()), player.get("name").getAsString());
                }
            } catch (IOException | RuntimeException failure) {
                LOGGER.error("Could not read offline kit player names.", failure);
            }
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            this.knownNames.put(player.getUuid(), player.getGameProfile().getName());
        }
    }

    public void reloadCollections() {
        try (var reader = Files.newBufferedReader(Path.of("config", "randomcollections", "config.json"))) {
            this.collections = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("collections");
        } catch (IOException | RuntimeException failure) {
            this.collections = null;
            LOGGER.error("Monthly reward collections could not be loaded; monthly claims will be rejected without consuming them.", failure);
        }
    }

    public void join(ServerPlayerEntity player) {
        this.knownPlayers.put(player.getGameProfile().getName(), player.getUuid());
        this.knownNames.put(player.getUuid(), player.getGameProfile().getName());
        this.permissionStates.remove(player.getUuid());
        this.reconcile(player.getServer(), player.getGameProfile().getName(), player.getUuid());
    }

    public void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            this.reconcile(server, player.getGameProfile().getName(), player.getUuid());
        }
        if (this.sweepIndex >= this.sweep.size()) {
            this.sweep = new ArrayList<>(this.knownPlayers.keySet());
            this.sweepIndex = 0;
        }
        for (int checked = 0; checked < 32 && this.sweepIndex < this.sweep.size(); checked++) {
            String name = this.sweep.get(this.sweepIndex++);
            if (server.getPlayerManager().getPlayer(this.knownPlayers.get(name)) == null) {
                this.reconcile(server, name, this.knownPlayers.get(name));
            }
        }
    }

    private int reconcile(MinecraftServer server, String name, UUID uuid) {
        ServerScoreboard scoreboard = server.getScoreboard();
        long now = System.currentTimeMillis() / 1000L;
        var startScore = scoreboard.getPlayerScore(name, objective(scoreboard, "gangs_cycle_start"));
        long previous = startScore.getScore();
        long start = cycleStart(previous, now);
        if (start != previous) {
            startScore.setScore((int)start);
            for (String key : KEYS) {
                scoreboard.getPlayerScore(name, objective(scoreboard, "gangs_claimed_" + key)).setScore(0);
            }
        }
        int state = 0;
        for (int kit = 0; kit < KEYS.length; kit++) {
            boolean available = available(kit, start, now, scoreboard.getPlayerScore(name, objective(scoreboard, "gangs_claimed_" + KEYS[kit])).getScore() != 0);
            scoreboard.getPlayerScore(name, objective(scoreboard, "gangs_perm_" + KEYS[kit])).setScore(available ? 1 : 0);
            if (available) {
                state |= 1 << kit;
            }
        }
        if (!Integer.valueOf(state).equals(this.permissionStates.get(uuid))) {
            this.updatePermissions(uuid, state);
        }
        return state;
    }

    private void updatePermissions(UUID uuid, int state) {
        try {
            LuckPerms luckPerms = LuckPermsProvider.get();
            this.permissionStates.put(uuid, state);
            luckPerms.getUserManager().modifyUser(uuid, user -> {
                for (int kit = 0; kit < KEYS.length; kit++) {
                    String permission = "goldclaim.kit." + KEYS[kit];
                    user.data().clear(node -> node.getKey().equals(permission));
                    user.data().add(Node.builder(permission).value((state & (1 << kit)) != 0).build());
                }
            }).exceptionally(failure -> {
                LOGGER.error("Could not update kit permissions for {}.", uuid, failure);
                return null;
            });
        } catch (IllegalStateException failure) {
            LOGGER.error("LuckPerms unavailable for kit reconciliation.", failure);
        }
    }

    public int claim(ServerCommandSource source, int kit) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Execute this command as the claiming player."));
            return 0;
        }
        String name = player.getGameProfile().getName();
        if ((this.reconcile(source.getServer(), name, player.getUuid()) & (1 << kit)) == 0) {
            player.sendMessage(Text.literal("[Kits] This kit is not available in your current 30-day cycle."), false);
            return 0;
        }
        try {
            List<ItemStack> rewards = kit == 3
                ? this.roll(player, new Identifier("gangs", "kits/" + TABLES[kit]), "monthly_bow_staff", "monthly_trinket_gem_totem")
                : this.roll(player, new Identifier("gangs", "kits/" + TABLES[kit]));
            List<ItemStack> inventory = new ArrayList<>();
            for (int slot = 0; slot < 36; slot++) {
                inventory.add(player.getInventory().getStack(slot).copy());
            }
            for (ItemStack reward : rewards) {
                ItemStack remaining = reward.copy();
                for (ItemStack stored : inventory) {
                    if (!stored.isEmpty() && ItemStack.canCombine(stored, remaining)) {
                        int moved = Math.min(remaining.getCount(), Math.max(0, stored.getMaxCount() - stored.getCount()));
                        stored.increment(moved);
                        remaining.decrement(moved);
                    }
                }
                for (int slot = 0; slot < inventory.size() && !remaining.isEmpty(); slot++) {
                    if (inventory.get(slot).isEmpty()) {
                        inventory.set(slot, remaining.copyWithCount(Math.min(remaining.getCount(), remaining.getMaxCount())));
                        remaining.decrement(inventory.get(slot).getCount());
                    }
                }
                if (!remaining.isEmpty()) {
                    player.sendMessage(Text.literal("[Kits] Not enough inventory space for the complete kit. Your claim remains available."), false);
                    return 0;
                }
            }
            for (int slot = 0; slot < inventory.size(); slot++) {
                player.getInventory().setStack(slot, inventory.get(slot));
            }
            player.getInventory().markDirty();
            player.currentScreenHandler.sendContentUpdates();
            source.getServer().getScoreboard().getPlayerScore(name, objective(source.getServer().getScoreboard(), "gangs_claimed_" + KEYS[kit])).setScore(1);
            this.reconcile(source.getServer(), name, player.getUuid());
            player.sendMessage(Text.literal("[Kits] " + TABLES[kit].replace('_', ' ') + " kit claimed!"), false);
            RecordingPipeline.record(new RecordingPipeline.Rewards(player, RecordingPipeline.RewardSource.KIT, rewards), false);
            RecordingPipeline.record(new RecordingPipeline.KitClaim(player, kit, System.currentTimeMillis()), false);
            return 1;
        } catch (RuntimeException failure) {
            LOGGER.error("Kit {} could not be generated for {}; no rewards were delivered and no claim consumed.", TABLES[kit], name, failure);
            player.sendMessage(Text.literal("[Kits] Kit rewards could not be loaded. Your claim remains available; please notify an admin."), false);
            return 0;
        }
    }

    /** Rolled event rewards; {@code bowStaffItems} counts items that came from the chance-based bow/staff collection. */
    record EventRoll(List<ItemStack> rewards, int bowStaffItems) {}

    /** Called once per player only after that player's Gems were granted and items delivered. */
    interface EventDelivery {
        void delivered(ServerPlayerEntity player, EventRoll roll);
    }

    public int giveEvent(ServerCommandSource source, Collection<ServerPlayerEntity> players) {
        return this.giveEvent(source, players, false, null);
    }

    int giveEvent(ServerCommandSource source, Collection<ServerPlayerEntity> players, boolean test, EventDelivery delivery) {
        int given = 0;
        for (ServerPlayerEntity player : players) {
            String name = player.getGameProfile().getName();
            List<ItemStack> rewards;
            EventRoll eventRoll;
            try {
                eventRoll = this.rollEvent(player);
                rewards = eventRoll.rewards();
            } catch (RuntimeException failure) {
                LOGGER.error("Event reward could not be generated for {}; nothing was given.", name, failure);
                source.sendError(Text.literal("[Event] Reward could not be generated for " + name + " (see server log)."));
                continue;
            }
            int gemGrant;
            try {
                gemGrant = source.getServer().getCommandManager().executeWithPrefix(
                    source.getServer().getCommandSource().withSilent(),
                    "ganggems grant @a[name=" + name + ",limit=1] " + EVENT_GEMS + " " + EVENT_GEM_REASON);
            } catch (RuntimeException failure) {
                LOGGER.error("Event Gems could not be granted to {}; no items were given.", name, failure);
                player.sendMessage(Text.literal("[Event] Your reward could not be granted; please notify an admin."), false);
                source.sendError(Text.literal("[Event] Gems could not be granted to " + name + " (see server log)."));
                continue;
            }
            if (gemGrant <= 0) {
                LOGGER.error("Event Gems could not be granted to {}; no items were given.", name);
                player.sendMessage(Text.literal("[Event] Your reward could not be granted; please notify an admin."), false);
                source.sendError(Text.literal("[Event] Gems could not be granted to " + name + " (see server log)."));
                continue;
            }
            if (test) {
                CollectionCredit.withoutCredit(() -> rewards.forEach(reward ->
                    player.getInventory().offerOrDrop(CollectionCredit.testReward(reward.copy()))));
            } else {
                for (ItemStack reward : rewards) {
                    player.getInventory().offerOrDrop(reward.copy());
                    if (delivery == null) CollectionCredit.granted(player, reward, reward.getCount());
                }
            }
            player.currentScreenHandler.sendContentUpdates();
            player.sendMessage(Text.literal("[Event] You received " + EVENT_GEMS
                + " Gems and event loot! Check your inventory."), false);
            LOGGER.info("Event reward for {}: {}", name, rewards);
            given++;
            if (delivery != null) {
                try {
                    delivery.delivered(player, eventRoll);
                } catch (RuntimeException failure) {
                    LOGGER.error("Event reward for {} was delivered but could not be recorded.", name, failure);
                }
            }
            if (delivery != null) {
                RecordingPipeline.record(new RecordingPipeline.Rewards(player, RecordingPipeline.RewardSource.EVENT, rewards), test);
            }
        }
        int total = given;
        source.sendFeedback(() -> Text.literal("[Event] Gave individually rolled rewards to " + total + " player(s)."), true);
        return total;
    }

    EventRoll rollEvent(ServerPlayerEntity player) {
        List<ItemStack> rewards = this.rollTable(player, EVENT_TABLE);
        int bowStaff = 0;
        for (String collection : EVENT_COLLECTIONS) {
            int added = this.addCollection(rewards, collection);
            if (collection.equals("event_bow_staff")) {
                bowStaff += added;
            }
        }
        return new EventRoll(rewards, bowStaff);
    }

    List<ItemStack> roll(ServerPlayerEntity player, Identifier id, String... collections) {
        List<ItemStack> rewards = this.rollTable(player, id);
        for (String collection : collections) {
            this.addCollection(rewards, collection);
        }
        return rewards;
    }

    private List<ItemStack> rollTable(ServerPlayerEntity player, Identifier id) {
        LootTable table = player.getServer().getLootManager().getLootTable(id);
        if (table == LootTable.EMPTY) {
            throw new IllegalStateException("Missing or invalid reward loot table: " + id);
        }
        LootContextParameterSet context = new LootContextParameterSet.Builder(player.getServerWorld())
            .add(LootContextParameters.ORIGIN, player.getPos()).add(LootContextParameters.THIS_ENTITY, player)
            .luck(player.getLuck()).build(LootContextTypes.CHEST);
        List<ItemStack> rewards = new ArrayList<>(table.generateLoot(context, RANDOM.nextLong()));
        if (rewards.isEmpty()) {
            throw new IllegalStateException("Reward loot table generated no rewards: " + id);
        }
        return rewards;
    }

    private int addCollection(List<ItemStack> rewards, String key) {
        if (this.collections == null || !this.collections.has(key)) {
            throw new IllegalStateException("Missing reward collection " + key);
        }
        JsonArray options = this.collections.getAsJsonArray(key);
        int total = 0;
        for (JsonElement option : options) {
            total = Math.addExact(total, option.getAsJsonObject().get("weight").getAsInt());
            for (JsonElement command : option.getAsJsonObject().getAsJsonArray("commands")) {
                parseReward(command.getAsString());
            }
        }
        int roll = RANDOM.nextInt(total);
        for (JsonElement option : options) {
            JsonObject value = option.getAsJsonObject();
            roll -= value.get("weight").getAsInt();
            if (roll < 0) {
                int added = 0;
                for (JsonElement command : value.getAsJsonArray("commands")) {
                    rewards.add(parseReward(command.getAsString()));
                    added++;
                }
                return added;
            }
        }
        return 0;
    }

    private static ItemStack parseReward(String command) {
        String[] parts = command.split("\\s+");
        if (parts.length != 4 || !parts[0].equals("give") || !parts[1].equals("%player%")) {
            throw new IllegalArgumentException("Unsupported monthly reward command: " + command);
        }
        Identifier item = Identifier.tryParse(parts[2]);
        int count = Integer.parseInt(parts[3]);
        if (item == null || !Registries.ITEM.containsId(item) || count <= 0) {
            throw new IllegalArgumentException("Invalid monthly reward: " + command);
        }
        return new ItemStack(Registries.ITEM.get(item), count);
    }

    private static ScoreboardObjective objective(ServerScoreboard scoreboard, String name) {
        ScoreboardObjective result = scoreboard.getNullableObjective(name);
        return result != null ? result : scoreboard.addObjective(name, ScoreboardCriterion.DUMMY, Text.literal(name), ScoreboardCriterion.RenderType.INTEGER);
    }
}