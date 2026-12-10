package com.elysium.goldclaim.mixin;

import dev.corgitaco.enhancedcelestials.api.lunarevent.LunarEvent;
import dev.corgitaco.enhancedcelestials.lunarevent.EnhancedCelestialsLunarForecastWorldData;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = EnhancedCelestialsLunarForecastWorldData.class, remap = false)
public abstract class CelestialTransitionMixin {
    @Shadow private RegistryEntry<LunarEvent> lastTickEvent;

    @Shadow public abstract RegistryEntry<LunarEvent> currentLunarEventHolder();

    @Inject(method = "baseTick", at = @At("RETURN"))
    private void goldclaim$rememberActualLunarEvent(CallbackInfo ci) {
        // The mod's day lookup also searches history, unlike its current-event lookup.
        this.lastTickEvent = this.currentLunarEventHolder();
    }
}
