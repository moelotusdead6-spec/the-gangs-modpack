package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.CollectionCredit;
import com.elysium.goldclaim.NeonChestLoot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenHandler.class)
abstract class RotatingRareClaimMixin {
    @Unique private ItemStack goldclaim$takeBefore = ItemStack.EMPTY;
    @Unique private Slot goldclaim$takeSlot;

    // Container takes (click, shift-click, hotbar swap) credit the taker; the player's own slots never do.
    @Inject(method = "onSlotClick", at = @At("HEAD"))
    private void goldclaim$snapshotContainerTake(int slot, int button, SlotActionType action, PlayerEntity player,
            CallbackInfo ci) {
        this.goldclaim$takeSlot = null;
        this.goldclaim$takeBefore = ItemStack.EMPTY;
        ScreenHandler handler = (ScreenHandler)(Object)this;
        if (!(player instanceof ServerPlayerEntity) || !CollectionCredit.creditableAction(action)
                || slot < 0 || slot >= handler.slots.size()) {
            return;
        }
        Slot clicked = handler.slots.get(slot);
        if (clicked.inventory == player.getInventory() || !clicked.hasStack()) return;
        this.goldclaim$takeSlot = clicked;
        this.goldclaim$takeBefore = clicked.getStack().copy();
    }

    @Inject(method = "onSlotClick", at = @At("RETURN"))
    private void goldclaim$claimRotatingRare(int slot, int button, SlotActionType action, PlayerEntity player,
            CallbackInfo ci) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            NeonChestLoot.claimed(serverPlayer, (ScreenHandler)(Object)this);
            Slot taken = this.goldclaim$takeSlot;
            ItemStack before = this.goldclaim$takeBefore;
            this.goldclaim$takeSlot = null;
            this.goldclaim$takeBefore = ItemStack.EMPTY;
            if (taken != null) {
                CollectionCredit.received(serverPlayer, before, CollectionCredit.takenCount(before, taken.getStack()));
            }
        }
    }
}
