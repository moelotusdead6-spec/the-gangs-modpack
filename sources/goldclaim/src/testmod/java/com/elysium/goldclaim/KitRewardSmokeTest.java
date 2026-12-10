package com.elysium.goldclaim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;

final class KitRewardSmokeTest {
    private static boolean verified;

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (verified || server.getTicks() < 40) return;
            verified = true;
            verify(server);
            try {
                Files.writeString(Path.of("policy-smoke-passed.txt"),
                    "PASS: every reward item exists in actual installed mod registries; all four kits deliver "
                    + "through SkiesKits COMMAND_CONSOLE; successful claims consumed exactly once; full-inventory, "
                    + "ineligible failures reach player despite silent console; failed claims not consumed; event "
                    + "rewards include three Pokemon plushies and each successful event credits 35 audited Gems.\n");
            } catch (IOException failure) {
                throw new IllegalStateException("Cannot record kit reward smoke result", failure);
            }
            server.stop(false);
        });
    }

    private static void verify(MinecraftServer server) {
        List<String> missing = new ArrayList<>();
        Path tables = Path.of("smoke-world", "datapacks", "gangs_kits", "data", "gangs", "loot_tables");
        try (var files = Files.walk(tables)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                validateItems(JsonParser.parseString(Files.readString(file)), missing);
            }
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot inspect kit tables", failure);
        }
        try {
            validateItems(JsonParser.parseString(Files.readString(Path.of("config", "randomcollections", "config.json"))), missing);
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot inspect monthly reward collections", failure);
        }
        require(missing.isEmpty(), "Unregistered reward items: " + missing);
        List<String> messages = new ArrayList<>();
        ServerPlayerEntity player = new ServerPlayerEntity(server, server.getOverworld(),
                new GameProfile(UUID.randomUUID(), "Kit" + UUID.randomUUID().toString().substring(0, 8))) {
            @Override public void sendMessage(Text text, boolean overlay) {
                messages.add(text.getString());
            }
        };
        player.networkHandler = new ServerPlayNetworkHandler(server,
            new ClientConnection(NetworkSide.SERVERBOUND), player);
        server.getPlayerManager().getPlayerList().add(player);
        server.getOverworld().onPlayerConnected(player);
        KitService service = new KitService();
        service.initialize(server);
        service.join(player);
        var scoreboard = server.getScoreboard();
        String name = player.getGameProfile().getName();
        scoreboard.getPlayerScore(name, scoreboard.getNullableObjective("gangs_cycle_start"))
            .setScore((int)(System.currentTimeMillis() / 1000 - 22L * 86400L));
        String[] keys = {"w1", "w2", "w3", "m"};
        String[] names = {"weekly_1", "weekly_2", "weekly_3", "monthly"};
        for (int kit = 0; kit < 4; kit++) {
            require(server.getLootManager().getLootTable(new Identifier("gangs", "kits/" + names[kit])) != LootTable.EMPTY,
                "Missing table " + names[kit]);
            player.getInventory().clear();
            messages.clear();
            dispatchKit(kit + 1 + "_" + names[kit], player);
            require(!player.getInventory().isEmpty(), "SkiesKits did not deliver " + names[kit] + ": " + messages);
            require(scoreboard.getPlayerScore(name, scoreboard.getNullableObjective("gangs_claimed_" + keys[kit]))
                .getScore() == 1, "Successful claim not recorded");
            require(messages.stream().anyMatch(message -> message.contains("kit claimed!")), "No success message");
            List<ItemStack> before = snapshot(player);
            messages.clear();
            require(service.claim(player.getCommandSource().withSilent(), kit) == 0, "Duplicate claim accepted");
            require(sameInventory(before, player), "Duplicate claim changed inventory");
            require(messages.stream().anyMatch(message -> message.contains("not available")), "Silent duplicate error");
        }
        scoreboard.getPlayerScore(name, scoreboard.getNullableObjective("gangs_claimed_w1")).setScore(0);
        for (int slot = 0; slot < 36; slot++) player.getInventory().setStack(slot, new ItemStack(Items.STONE, 64));
        List<ItemStack> before = snapshot(player);
        messages.clear();
        require(service.claim(player.getCommandSource().withSilent(), 0) == 0, "Full inventory claim accepted");
        require(sameInventory(before, player), "Failed claim modified inventory");
        require(scoreboard.getPlayerScore(name, scoreboard.getNullableObjective("gangs_claimed_w1")).getScore() == 0,
            "Failed claim consumed");
        require(messages.stream().anyMatch(message -> message.contains("inventory space")), "Silent inventory error");
        verifyEvent(server, service, player, messages);
        server.getPlayerManager().getPlayerList().remove(player);
        server.getOverworld().removePlayer(player, net.minecraft.entity.Entity.RemovalReason.DISCARDED);
    }

    private static void verifyEvent(MinecraftServer server, KitService service, ServerPlayerEntity player, List<String> messages) {
        require(server.getLootManager().getLootTable(KitService.EVENT_TABLE) != LootTable.EMPTY, "Missing event table");
        require(FabricLoader.getInstance().isModLoaded("gangsplushies"), "Gangs Plushies is required for event rewards");
        require(FabricLoader.getInstance().isModLoaded("gangsgems"), "Gang Gems is required for event rewards");
        int pool = 64;
        int rolls = pool * 100;
        Map<String, Integer> weapons = new java.util.TreeMap<>();
        int largePlushies = 0;
        int gangSwords = 0;
        String last = null;
        int repeats = 0;
        for (int roll = 0; roll < rolls; roll++) {
            List<String> rolled = new java.util.ArrayList<>();
            int standardPlushies = 0;
            int largePlushiesThisRoll = 0;
            int gangSwordsThisRoll = 0;
            for (ItemStack stack : service.roll(player, KitService.EVENT_TABLE, KitService.EVENT_COLLECTIONS)) {
                String id = Registries.ITEM.getId(stack.getItem()).toString();
                if ((id.startsWith("simplyswords:") || id.startsWith("simplymore:"))
                        && !id.endsWith("_gem") && !id.equals("simplyswords:empowered_remnant")) {
                    rolled.add(id);
                }
                if (id.equals("gangsplushies:plushie")) {
                    NbtCompound itemNbt = stack.getNbt();
                    require(itemNbt != null && itemNbt.contains("Plushie"), "Event plushie has no data");
                    NbtCompound plushie = itemNbt.getCompound("Plushie");
                    String plushieId = plushie.getString("Id");
                    require(!plushieId.isEmpty() && !plushie.getString("Species").isEmpty(),
                        "Event plushie is missing its Pokemon identity");
                    if (plushie.getString("ModelId").isEmpty()) {
                        standardPlushies++;
                    } else {
                        require(!plushie.getString("ModelId").equals(plushieId), "Large plushie model is invalid");
                        largePlushiesThisRoll++;
                    }
                }
                if (id.startsWith("gangshats:sword_")) gangSwordsThisRoll++;
                require(!id.equals("minecraft:wither_skeleton_skull"), "Event still contains wither skeleton skulls");
            }
            require(rolled.size() == 1, "Event roll must contain exactly one unique weapon: " + rolled);
            require(standardPlushies == 3, "Event roll must include exactly three standard Pokemon plushies");
            require(largePlushiesThisRoll <= 1 && gangSwordsThisRoll <= 1
                    && largePlushiesThisRoll + gangSwordsThisRoll <= 1,
                "The 10% event bonus must produce at most one gang sword or large Pokemon plushie");
            largePlushies += largePlushiesThisRoll;
            gangSwords += gangSwordsThisRoll;
            weapons.merge(rolled.get(0), 1, Integer::sum);
            if (rolled.get(0).equals(last)) repeats++;
            last = rolled.get(0);
        }
        double expected = (double) rolls / pool;
        double chiSquare = weapons.values().stream().mapToDouble(count -> Math.pow(count - expected, 2) / expected).sum();
        System.out.println("[KitRewardSmokeTest] Event weapon distribution over " + rolls + " rolls (expected "
            + expected + " each, chi-square " + String.format("%.1f", chiSquare) + " for " + (pool - 1)
            + " d.f., back-to-back repeats " + repeats + " vs ~" + (rolls / pool) + " expected): " + weapons);
        require(weapons.size() == pool, "Not every unique weapon appeared: " + weapons.size() + " of " + pool);
        require(weapons.values().stream().allMatch(count -> count < expected * 2),
            "A unique weapon is heavily over-represented: " + weapons);
        require(chiSquare < 120, "Unique weapon distribution is not uniform (chi-square " + chiSquare + ")");
        int bonusRewards = largePlushies + gangSwords;
        require(bonusRewards > rolls * 0.085 && bonusRewards < rolls * 0.115,
            "The 10% gang sword/large plushie bonus rate is incorrect: " + bonusRewards + " of " + rolls);
        require(largePlushies > rolls * 0.018 && largePlushies < rolls * 0.032,
            "Large Pokemon plushies are not a 1-in-4 option within the 10% bonus pool: " + largePlushies);
        player.getInventory().clear();
        messages.clear();
        long balanceBefore = eventGemBalance(server, player.getUuid());
        int auditsBefore = eventGemAuditCount(server, player.getUuid());
        int given = service.giveEvent(server.getCommandSource().withSilent(), List.of(player));
        require(given == 1 && !player.getInventory().isEmpty(), "Event reward not delivered");
        require(messages.stream().anyMatch(message -> message.contains("35 Gems and event loot")), "No event message");
        require(eventGemBalance(server, player.getUuid()) == balanceBefore + 35,
            "Successful event did not grant 35 Gems");
        for (int slot = 0; slot < 36; slot++) player.getInventory().setStack(slot, new ItemStack(Items.STONE, 64));
        require(service.giveEvent(server.getCommandSource().withSilent(), List.of(player)) == 1,
            "Full-inventory event reward rejected instead of dropped");
        require(eventGemBalance(server, player.getUuid()) == balanceBefore + 70,
            "Full-inventory event did not grant 35 Gems");
        require(eventGemAuditCount(server, player.getUuid()) == auditsBefore + 2,
            "Event Gem grants were not audited with reason EVENT");
    }

    private static long eventGemBalance(MinecraftServer server, UUID player) {
        JsonObject wallet = readWallet(server);
        JsonObject accounts = wallet.getAsJsonObject("accounts");
        JsonObject account = accounts == null ? null : accounts.getAsJsonObject(player.toString());
        return account == null ? 0 : account.get("balance").getAsLong();
    }

    private static int eventGemAuditCount(MinecraftServer server, UUID player) {
        JsonObject audits = readWallet(server).getAsJsonObject("audits");
        if (audits == null) return 0;
        int count = 0;
        for (Map.Entry<String, JsonElement> entry : audits.entrySet()) {
            JsonObject audit = entry.getValue().getAsJsonObject();
            if (audit.get("player").getAsString().equals(player.toString())
                    && audit.get("action").getAsString().equals("grant")
                    && audit.get("gems").getAsLong() == 35
                    && audit.get("reason").getAsString().equals("EVENT")) {
                count++;
            }
        }
        return count;
    }

    private static JsonObject readWallet(MinecraftServer server) {
        Path wallet = server.getSavePath(WorldSavePath.ROOT).resolve("gangsgems").resolve("wallet.json");
        try {
            return Files.exists(wallet) ? JsonParser.parseString(Files.readString(wallet)).getAsJsonObject() : new JsonObject();
        } catch (IOException failure) {
            throw new IllegalStateException("Could not inspect event Gem wallet", failure);
        }
    }

    private static void dispatchKit(String key, ServerPlayerEntity player) {
        try {
            Class<?> manager = Class.forName("com.pokeskies.skieskits.config.ConfigManager");
            Object companion = manager.getField("Companion").get(null);
            Object configured = companion.getClass().getMethod("getKITS").invoke(companion);
            require(configured instanceof Map<?, ?>, "SkiesKits configuration is not a kit map");
            Object kit = ((Map<?, ?>)configured).get(key);
            require(kit != null, "SkiesKits did not load " + key);
            kit.getClass().getMethod("claim", String.class, ServerPlayerEntity.class, boolean.class, boolean.class)
                .invoke(kit, key, player, false, false);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot exercise installed SkiesKits claim", failure);
        }
    }

    private static void validateItems(JsonElement element, List<String> missing) {
        if (element.isJsonObject()) {
            var object = element.getAsJsonObject();
            if (object.has("type") && object.get("type").getAsString().equals("minecraft:item")) {
                String name = object.get("name").getAsString();
                if (!Registries.ITEM.containsId(new Identifier(name))) missing.add(name);
            }
            for (var entry : object.entrySet()) validateItems(entry.getValue(), missing);
        } else if (element.isJsonArray()) {
            for (var entry : element.getAsJsonArray()) validateItems(entry, missing);
        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String command = element.getAsString();
            if (command.startsWith("give %player% ")) {
                String item = command.split("\\s+")[2];
                if (!Registries.ITEM.containsId(new Identifier(item))) missing.add(item);
            }
        }
    }

    private static List<ItemStack> snapshot(ServerPlayerEntity player) {
        List<ItemStack> result = new ArrayList<>();
        for (int slot = 0; slot < 36; slot++) result.add(player.getInventory().getStack(slot).copy());
        return result;
    }

    private static boolean sameInventory(List<ItemStack> before, ServerPlayerEntity player) {
        for (int slot = 0; slot < 36; slot++) {
            if (!ItemStack.areEqual(before.get(slot), player.getInventory().getStack(slot))) return false;
        }
        return true;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
