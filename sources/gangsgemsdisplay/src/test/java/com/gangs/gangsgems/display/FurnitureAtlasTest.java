package com.gangs.gangsgems.display;

import net.conczin.immersive_furniture.config.Config;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FurnitureAtlasTest {
    @Test
    public void raisesAtlasWithoutChangingOtherPreferences() {
        Config config = new Config("test");
        config.bakedAtlasSize = 1024;
        config.maxAtlasSize = 4096;
        config.favorites.add("favorite");
        config.requiredCraftingPermissionLevel = 2;
        config.entityAtlasSize = 512;

        GemDisplayClient.configureFurnitureAtlas(config);

        assertEquals(8192, config.bakedAtlasSize);
        assertEquals(8192, config.maxAtlasSize);
        assertEquals("favorite", config.favorites.get(0));
        assertEquals(2, config.requiredCraftingPermissionLevel);
        assertEquals(512, config.entityAtlasSize);
    }

    @Test
    public void keepsHigherValidSizesAndRepairsInvalidSizes() {
        Config config = new Config("test");
        config.bakedAtlasSize = 16384;
        config.maxAtlasSize = 16384;
        GemDisplayClient.configureFurnitureAtlas(config);
        assertEquals(16384, config.bakedAtlasSize);
        assertEquals(16384, config.maxAtlasSize);

        config.bakedAtlasSize = 1234;
        config.maxAtlasSize = 1234;
        GemDisplayClient.configureFurnitureAtlas(config);
        assertEquals(8192, config.bakedAtlasSize);
        assertEquals(8192, config.maxAtlasSize);
    }
}
