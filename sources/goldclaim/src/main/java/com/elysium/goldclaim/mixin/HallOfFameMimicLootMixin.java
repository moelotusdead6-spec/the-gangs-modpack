package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.GoldClaimMod;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
abstract class HallOfFameMimicLootMixin {
    @Unique private static final Identifier GOLDCLAIM_MIMIC = new Identifier("artifacts", "mimic");

    @Redirect(method = "dropLoot", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/loot/LootTable;generateLoot(Lnet/minecraft/loot/context/LootContextParameterSet;JLjava/util/function/Consumer;)V"))
    private void goldclaim$announceMimicLoot(LootTable table, LootContextParameterSet context, long seed,
            Consumer<ItemStack> drop) {
        var entity = (LivingEntity) (Object) this;
        if (!GOLDCLAIM_MIMIC.equals(Registries.ENTITY_TYPE.getId(entity.getType()))) {
            table.generateLoot(context, seed, drop);
            return;
        }
        var killer = context.getOptional(LootContextParameters.KILLER_ENTITY);
        var credited = killer instanceof ServerPlayerEntity ? killer : context.getOptional(LootContextParameters.LAST_DAMAGE_PLAYER);
        if (!(credited instanceof ServerPlayerEntity player)) {
            table.generateLoot(context, seed, drop);
            return;
        }
        List<ItemStack> rewards = new ArrayList<>();
        table.generateLoot(context, seed, stack -> {
            drop.accept(stack);
            rewards.add(stack);
        });
        GoldClaimMod.announceHallOfFamePull(player, rewards);
    }
}
