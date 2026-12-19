package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.HallOfFameMimicDrops;
import java.util.function.Consumer;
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
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks LootTable rather than LivingEntity.dropLoot: gangsdragonloot already @Redirects that call, and a second
 * redirect on the same call is a fatal mixin conflict. Only wraps the drop consumer, so it stacks with other mods.
 */
@Mixin(LootTable.class)
abstract class HallOfFameMimicLootMixin {
    @Unique private static final Identifier GOLDCLAIM_MIMIC = new Identifier("artifacts", "mimic");

    @ModifyVariable(method = "generateLoot(Lnet/minecraft/loot/context/LootContextParameterSet;JLjava/util/function/Consumer;)V",
        at = @At("HEAD"), argsOnly = true)
    private Consumer<ItemStack> goldclaim$collectMimicLoot(Consumer<ItemStack> drop, LootContextParameterSet context) {
        if (drop instanceof HallOfFameMimicDrops) return drop;
        var entity = context.getOptional(LootContextParameters.THIS_ENTITY);
        if (entity == null || !GOLDCLAIM_MIMIC.equals(Registries.ENTITY_TYPE.getId(entity.getType()))) return drop;
        var killer = context.getOptional(LootContextParameters.KILLER_ENTITY);
        var credited = killer instanceof ServerPlayerEntity ? killer : context.getOptional(LootContextParameters.LAST_DAMAGE_PLAYER);
        return credited instanceof ServerPlayerEntity player ? new HallOfFameMimicDrops(drop, player) : drop;
    }

    @Inject(method = "generateLoot(Lnet/minecraft/loot/context/LootContextParameterSet;JLjava/util/function/Consumer;)V",
        at = @At("RETURN"))
    private void goldclaim$announceMimicLoot(LootContextParameterSet context, long seed, Consumer<ItemStack> drop,
            CallbackInfo ci) {
        if (drop instanceof HallOfFameMimicDrops mimic) {
            mimic.announce();
        }
    }
}