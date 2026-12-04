package com.gangs.hubweather.mixin;

import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {
    @Inject(method = "tickWeather", at = @At("HEAD"), cancellable = true)
    private void gangshubweather$snowInHub(CallbackInfo ci) {
        ServerWorld world = (ServerWorld) (Object) this;
        if (world.getRegistryKey().getValue().toString().equals("gangs:hub")) {
            world.setRainGradient(1.0f);
            world.setThunderGradient(0.0f);
            ci.cancel();
        }
    }
}
