package com.elysium.goldclaim.mixin;

import com.elysium.goldclaim.CollectionCredit;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.brigadier.ParseResults;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CommandManager.class)
public abstract class CommandCollectionCreditMixin {
    @WrapMethod(method = "execute(Lcom/mojang/brigadier/ParseResults;Ljava/lang/String;)I")
    private int goldclaim$noOperatorCredit(ParseResults<ServerCommandSource> parse, String command,
            Operation<Integer> original) {
        return CollectionCredit.duringCommand(parse, () -> original.call(parse, command));
    }
}
