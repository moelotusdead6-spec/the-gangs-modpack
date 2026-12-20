package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.NeonChestLoot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenHandler.class)
abstract class RotatingRareClaimMixin {
    @Inject(method = "onSlotClick", at = @At("RETURN"))
    private void goldclaim$claimRotatingRare(int slot, int button, SlotActionType action, PlayerEntity player,
            CallbackInfo ci) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            NeonChestLoot.claimed(serverPlayer, (ScreenHandler)(Object)this);
        }
    }
}
