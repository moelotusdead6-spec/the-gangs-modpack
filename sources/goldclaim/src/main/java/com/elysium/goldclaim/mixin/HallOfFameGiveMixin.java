package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.GoldClaimMod;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import java.util.List;
import net.minecraft.command.argument.ItemStackArgument;
import net.minecraft.server.command.GiveCommand;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GiveCommand.class)
abstract class HallOfFameGiveMixin {
    @Inject(method = "execute", at = @At("RETURN"))
    private static void goldclaim$announceGive(ServerCommandSource source, ItemStackArgument item,
            Collection<ServerPlayerEntity> players, int count, CallbackInfoReturnable<Integer> result) {
        if (result.getReturnValueI() <= 0) return;
        try {
            var items = List.of(item.createStack(1, false));
            for (var player : players) GoldClaimMod.announceHallOfFamePull(player, items);
        } catch (CommandSyntaxException | RuntimeException failure) {
            LoggerFactory.getLogger("GoldClaim/HallOfFame").warn("Could not inspect the granted item for Hall of Fame.");
        }
    }
}
