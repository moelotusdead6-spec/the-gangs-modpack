package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.GoldClaimMod;
import java.util.OptionalInt;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class CollectionLogContainerSweepMixin {
    @Inject(method = "openHandledScreen", at = @At("RETURN"))
    private void goldclaim$sweepInertCollectionLogs(NamedScreenHandlerFactory factory,
            CallbackInfoReturnable<OptionalInt> callback) {
        if (callback.getReturnValue().isEmpty()) return;
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        GoldClaimMod.sweepCollectionLogs(player, player.currentScreenHandler);
    }
}
