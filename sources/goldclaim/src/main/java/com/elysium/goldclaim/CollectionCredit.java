package com.elysium.goldclaim;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import java.util.function.Supplier;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

/** Server-side Collection Log credit for items that legitimately enter a player's inventory. */
public final class CollectionCredit {
    private static final ThreadLocal<int[]> PRIVILEGED_COMMANDS = ThreadLocal.withInitial(() -> new int[1]);
    static final String TEST_REWARD = "GoldClaimTestReward";

    private CollectionCredit() {}

    /** Credits each catalog item a survival player receives from outside their own inventory. */
    public static void received(ServerPlayerEntity player, ItemStack before, int taken) {
        if (PRIVILEGED_COMMANDS.get()[0] > 0) return;
        granted(player, before, taken);
    }

    /** Credits a server-delivered reward even when an operator command triggered the delivery. */
    static void granted(ServerPlayerEntity player, ItemStack before, int taken) {
        if (player == null || before == null || before.isEmpty() || taken <= 0
                || !eligible(player.getAbilities().creativeMode, GoldClaimMod.isPvpWorld(player.getServerWorld()))) {
            return;
        }
        GoldClaimMod.recordCollectionPickup(player, before.copyWithCount(1));
    }

    /**
     * Runs a command with item credit suppressed when any node in it is operator-only (/give, /plushie give,
     * /loot, /execute ... give, /function): admin-spawned items never light a slot.
     */
    public static <T> T duringCommand(ParseResults<ServerCommandSource> parse, Supplier<T> command) {
        if (!privileged(parse)) return command.get();
        int[] depth = PRIVILEGED_COMMANDS.get();
        depth[0]++;
        try {
            return command.get();
        } finally {
            depth[0]--;
        }
    }

    /** Delivers items without lighting any slot (test-scope rewards). */
    static void withoutCredit(Runnable delivery) {
        int[] depth = PRIVILEGED_COMMANDS.get();
        depth[0]++;
        try {
            delivery.run();
        } finally {
            depth[0]--;
        }
    }

    /**
     * Tags a test-scope reward so it never lights a slot, even if it overflows onto the ground and is picked up
     * later or is moved through a chest.
     */
    static ItemStack testReward(ItemStack stack) {
        if (!stack.isEmpty()) stack.getOrCreateNbt().putBoolean(TEST_REWARD, true);
        return stack;
    }

    static boolean privileged(ParseResults<ServerCommandSource> parse) {
        if (parse == null) return false;
        ServerCommandSource ordinary = parse.getContext().getSource().withLevel(0);
        for (CommandContextBuilder<ServerCommandSource> context = parse.getContext(); context != null;
                context = context.getChild()) {
            for (ParsedCommandNode<ServerCommandSource> node : context.getNodes()) {
                if (!node.getNode().canUse(ordinary)) return true;
            }
        }
        return false;
    }

    public static boolean eligible(boolean creative, boolean pvp) {
        return !creative && !pvp;
    }

    public static boolean creditableAction(SlotActionType action) {
        return action == SlotActionType.PICKUP || action == SlotActionType.QUICK_MOVE || action == SlotActionType.SWAP;
    }

    /** Items that left a slot during one click: the count drop of the same stack, or all of it when replaced. */
    public static int takenCount(ItemStack before, ItemStack after) {
        if (before == null || before.isEmpty()) return 0;
        if (after == null || after.isEmpty()) return before.getCount();
        if (!ItemStack.canCombine(before, after)) return before.getCount();
        return Math.max(0, before.getCount() - after.getCount());
    }

    static CollectionCatalog.Entry entry(ItemStack stack, CollectionCatalog catalog) {
        if (catalog == null || stack == null || stack.isEmpty()) return null;
        NbtCompound root = stack.getNbt();
        if (root != null && root.getBoolean(TEST_REWARD)) return null;
        NbtCompound plushie = stack.getSubNbt("Plushie");
        if (plushie != null) {
            String id = plushie.getString("Id");
            if (id.isEmpty()) id = plushie.getString("ModelId");
            if (id.isEmpty()) return null;
            boolean large = ChampionshipService.isLargePlushie(stack.getNbt());
            if (large && !id.endsWith("_large")) id += "_large";
            return catalog.get(large ? CollectionCatalog.LARGE_PLUSHIES : CollectionCatalog.PLUSHIES, id);
        }
        return entry(Registries.ITEM.getId(stack.getItem()).toString(), catalog);
    }

    static CollectionCatalog.Entry entry(String itemId, CollectionCatalog catalog) {
        CollectionCatalog.Entry neon = catalog.get(CollectionCatalog.NEONS, itemId);
        if (neon != null) return neon;
        CollectionCatalog.Entry plushie = catalog.plushie(itemId);
        return plushie != null ? plushie : catalog.get(CollectionCatalog.ARTIFACTS, itemId);
    }
}
