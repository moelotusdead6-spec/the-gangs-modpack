package com.elysium.goldclaim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/** Forwards a Mimic's loot unchanged while remembering it for the Hall of Fame announcement. */
public final class HallOfFameMimicDrops implements Consumer<ItemStack> {
    private final Consumer<ItemStack> drop;
    private final ServerPlayerEntity player;
    private final List<ItemStack> rewards = new ArrayList<>();

    public HallOfFameMimicDrops(Consumer<ItemStack> drop, ServerPlayerEntity player) {
        this.drop = drop;
        this.player = player;
    }

    @Override
    public void accept(ItemStack stack) {
        this.drop.accept(stack);
        this.rewards.add(stack);
    }

    private boolean announced;

    public void announce() {
        if (this.announced || this.rewards.isEmpty()) return;
        this.announced = true;
        RecordingPipeline.record(new RecordingPipeline.Rewards(this.player, RecordingPipeline.RewardSource.MIMIC_ROLL,
            this.rewards), false);
    }
}