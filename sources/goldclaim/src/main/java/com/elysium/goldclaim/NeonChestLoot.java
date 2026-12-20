package com.elysium.goldclaim;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootDataType;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContext;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.random.Random;

public final class NeonChestLoot {
    private static final String RECEIPT = "goldclaim:rsw_neon";
    private static Set<LootTable> chests = Set.of();

    private NeonChestLoot() {}

    static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(NeonChestLoot::index);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) index(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> chests = Set.of());
    }

    private static void index(MinecraftServer server) {
        var manager = server.getLootManager();
        Set<LootTable> tables = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var id : manager.getIds(LootDataType.LOOT_TABLES)) {
            if (id.getPath().startsWith("chests/")) tables.add(manager.getLootTable(id));
        }
        tables.remove(LootTable.EMPTY);
        chests = tables;
    }

    static boolean wins(Random random) {
        return random.nextInt(1000) == 0;
    }

    public static void roll(LootTable table, LootContext context, List<ItemStack> loot) {
        if (!GoldClaimMod.isRswWorld(context.getWorld()) || !chests.contains(table)) return;
        for (var id : RareRotation.active(RareRotation.Pool.NEONS)) {
            if (wins(context.getRandom()) && Registries.ITEM.containsId(id)) {
                var stack = new ItemStack(Registries.ITEM.get(id));
                stack.getOrCreateNbt().putBoolean(RECEIPT, true);
                loot.add(stack);
            }
        }
    }

    public static void claimed(ServerPlayerEntity player, ScreenHandler handler) {
        if (!GoldClaimMod.isRswWorld(player.getServerWorld())) return;
        claim(player, handler.getCursorStack());
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            claim(player, player.getInventory().getStack(slot));
        }
    }

    private static void claim(ServerPlayerEntity player, ItemStack stack) {
        if (stack.isEmpty() || stack.getNbt() == null || !stack.getNbt().getBoolean(RECEIPT)) return;
        stack.removeSubNbt(RECEIPT);
        var hall = GoldClaimMod.hallOfFame();
        if (hall != null) hall.neon(player, RareRotation.name(Registries.ITEM.getId(stack.getItem())));
    }
}
