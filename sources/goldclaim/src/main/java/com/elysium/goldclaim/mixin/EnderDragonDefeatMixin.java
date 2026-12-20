package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.BossHallOfFame;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnderDragonEntity.class)
abstract class EnderDragonDefeatMixin {
    // Flying dragons jump back to 1 HP to land and animate after the killing blow.
    @WrapOperation(method = "damagePart", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/boss/dragon/EnderDragonEntity;parentDamage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean goldclaim$recordLethalHit(EnderDragonEntity dragon, DamageSource source, float amount,
            Operation<Boolean> original) {
        boolean alive = !dragon.isDead();
        boolean damaged = original.call(dragon, source, amount);
        if (alive && dragon.isDead()) BossHallOfFame.defeated(dragon, source);
        return damaged;
    }
}
