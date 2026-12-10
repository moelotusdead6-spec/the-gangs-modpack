package com.elysium.goldclaim;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.PersistentState;

public final class ClaimToolState extends PersistentState {
    private static final String ID = "goldclaim_claimtool";
    private static final long COOLDOWN_MILLIS = 600_000L;
    private final Map<UUID, Long> nextUse = new HashMap<>();

    static ClaimToolState fromNbt(NbtCompound nbt) {
        ClaimToolState state = new ClaimToolState();
        NbtList players = nbt.getList("Players", NbtCompound.COMPOUND_TYPE);
        for (int index = 0; index < players.size(); index++) {
            NbtCompound player = players.getCompound(index);
            state.nextUse.put(player.getUuid("Uuid"), player.getLong("NextUse"));
        }
        return state;
    }

    long remainingMillis(UUID player, long now) {
        return Math.max(0L, nextUse.getOrDefault(player, 0L) - now);
    }

    void recordUse(UUID player, long now) {
        nextUse.put(player, now + COOLDOWN_MILLIS);
        markDirty();
    }

    public static int give(ServerCommandSource source) {
        return give(source, System.currentTimeMillis());
    }

    static int give(ServerCommandSource source, long now) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Only players can use /claimtool."));
            return 0;
        }
        var states = source.getServer().getOverworld().getPersistentStateManager();
        ClaimToolState state = states.getOrCreate(ClaimToolState::fromNbt, ClaimToolState::new, ID);
        long remaining = state.remainingMillis(player.getUuid(), now);
        if (remaining > 0) {
            long seconds = (remaining + 999L) / 1000L;
            source.sendError(Text.literal("Claim tool cooldown: " + seconds / 60L + "m "
                + seconds % 60L + "s remaining."));
            return 0;
        }
        ItemStack tool = new ItemStack(Items.GOLDEN_SHOVEL);
        tool.setCustomName(Text.literal("Claim tool"));
        if (!player.getInventory().insertStack(tool)) {
            source.sendError(Text.literal("Make room in your inventory for the Claim tool. No cooldown was used."));
            return 0;
        }
        state.recordUse(player.getUuid(), now);
        states.save();
        player.currentScreenHandler.sendContentUpdates();
        source.sendFeedback(() -> Text.literal("Claim tool received. You can request another in 10 minutes."), false);
        return 1;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList players = new NbtList();
        nextUse.forEach((uuid, time) -> {
            NbtCompound player = new NbtCompound();
            player.putUuid("Uuid", uuid);
            player.putLong("NextUse", time);
            players.add(player);
        });
        nbt.put("Players", players);
        return nbt;
    }
}
