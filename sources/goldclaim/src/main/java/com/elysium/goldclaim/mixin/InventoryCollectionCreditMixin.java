package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.CollectionCredit;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Ground pickups, /give, mailbox claims and player-market purchases all deliver through insertStack.
@Mixin(PlayerInventory.class)
abstract class InventoryCollectionCreditMixin {
    @Shadow @Final public PlayerEntity player;
    @Unique private ItemStack goldclaim$inserting = ItemStack.EMPTY;

    @Inject(method = "insertStack(ILnet/minecraft/item/ItemStack;)Z", at = @At("HEAD"))
    private void goldclaim$snapshotInsert(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        this.goldclaim$inserting = this.player instanceof ServerPlayerEntity && stack != null ? stack.copy() : ItemStack.EMPTY;
    }

    @Inject(method = "insertStack(ILnet/minecraft/item/ItemStack;)Z", at = @At("RETURN"))
    private void goldclaim$creditInsert(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        ItemStack before = this.goldclaim$inserting;
        this.goldclaim$inserting = ItemStack.EMPTY;
        if (this.player instanceof ServerPlayerEntity serverPlayer && !before.isEmpty()) {
            CollectionCredit.received(serverPlayer, before, before.getCount() - stack.getCount());
        }
    }
}
