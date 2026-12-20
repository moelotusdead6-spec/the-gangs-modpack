package com.elysium.goldclaim.mixin;

import java.util.List;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "vazkii.botania.common.entity.GaiaGuardianEntity", remap = false)
public interface GaiaGuardianAccess {
    @Accessor("playersWhoAttacked")
    List<UUID> goldclaim$attackers();

    @Accessor("hardMode")
    boolean goldclaim$isHardMode();
}
