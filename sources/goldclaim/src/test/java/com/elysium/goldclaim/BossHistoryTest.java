package com.elysium.goldclaim;

import static org.junit.Assert.*;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.Test;

public class BossHistoryTest {
    @Test
    public void firstKillPersistsIndependentlyForEachPlayerAndBoss() {
        var first = new UUID(0, 1);
        var second = new UUID(0, 2);
        var history = new BossHallOfFame.History();
        assertTrue(history.record(first, "minecraft:wither"));
        assertFalse(history.record(first, "minecraft:wither"));
        var reloaded = new BossHallOfFame.History(history.writeNbt(new NbtCompound()));
        assertFalse(reloaded.record(first, "minecraft:wither"));
        assertTrue(reloaded.record(second, "minecraft:wither"));
        assertTrue(reloaded.record(first, "minecraft:ender_dragon"));
    }
}
