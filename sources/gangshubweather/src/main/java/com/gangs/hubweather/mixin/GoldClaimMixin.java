package com.gangs.hubweather.mixin;

import com.elysium.goldclaim.GoldClaimMod;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GoldClaimMod.class, remap = false)
public abstract class GoldClaimMixin {
    @Inject(method = "teleportToWorkshop", at = @At("HEAD"), cancellable = true, remap = false)
    private void gangshubweather$disableWorkshop(ServerCommandSource source, CallbackInfoReturnable<Integer> cir) {
        source.sendError(Text.literal("The workshop is unavailable while the holiday hub is active."));
        cir.setReturnValue(0);
    }
}
