package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.NeonChestLoot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LootTable.class)
abstract class RotatingChestLootMixin {
    @WrapOperation(method = "supplyInventory", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/loot/LootTable;generateLoot(Lnet/minecraft/loot/context/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> goldclaim$rollRotatingRares(LootTable table, LootContext context,
            Operation<ObjectArrayList<ItemStack>> original) {
        var loot = original.call(table, context);
        NeonChestLoot.roll(table, context, loot);
        return loot;
    }
}
