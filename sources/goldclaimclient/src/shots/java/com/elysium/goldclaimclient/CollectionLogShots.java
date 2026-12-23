package com.elysium.goldclaimclient;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

/** Test-only: drives the Collection Log through fixed states and saves a screenshot of each. Never shipped. */
public final class CollectionLogShots implements ClientModInitializer {
    private interface Step {
        boolean run(MinecraftClient client) throws Exception;
    }

    private final List<Step> steps = new ArrayList<>();
    private int index;
    private int wait;

    @Override
    public void onInitializeClient() {
        String[] tabs = {"Everything", "Plushies", "Large Plushies", "Cosmetics", "Mounts", "Neon Signs", "Artifacts",
            "Bosses"};
        delay(200);
        command("gamemode survival");
        command("effect give @s minecraft:resistance 600 4 true");
        command("time set noon");
        command("weather clear");
        command("give @s neon-wall-wonders-gwbzt3mk:neon_arcade_alien");
        command("give @s artifacts:anglers_hat");
        command("give @s gangsplushies:plushie{Plushie:{Id:\"abra\",Species:\"cobblemon:abra\",Aspects:[]}}");
        command("summon minecraft:wither ~ ~ ~8 {NoAI:1b,Invul:0}");
        command("damage @e[type=minecraft:wither,limit=1,sort=nearest] 5000 minecraft:player_attack by @s");
        command("summon bosses_of_mass_destruction:lich ~ ~ ~8 {NoAI:1b}");
        command("damage @e[type=bosses_of_mass_destruction:lich,limit=1,sort=nearest] 5000 minecraft:player_attack by @s");
        command("kill @e[type=item]");
        openLog();
        for (String tab : tabs) shot("dark-day-" + slug(tab), "Dark", tab, "ALL", true, "");
        shot("dark-day-bosses-owned", "Dark", "Bosses", "OWNED", true, "");
        // A second capture seconds later must match the first pixel-for-pixel: boss icons are static stills.
        shot("dark-day-bosses-later", "Dark", "Bosses", "ALL", true, "");
        shot("light-day-bosses", "Light", "Bosses", "ALL", true, "");
        shot("mid-day-bosses", "Mid", "Bosses", "ALL", true, "");
        shot("dark-day-everything-owned", "Dark", "Everything", "OWNED", true, "");
        shot("dark-day-search-global", "Dark", "Everything", "ALL", true, "alien");
        shot("dark-day-search-category", "Dark", "Neon Signs", "ALL", false, "arcade");
        for (String theme : new String[] {"Light", "Mid"}) {
            shot(theme.toLowerCase() + "-day-everything", theme, "Everything", "ALL", true, "");
            shot(theme.toLowerCase() + "-day-category-scope", theme, "Bosses", "ALL", false, "");
        }
        shot("dark-day-category-scope", "Dark", "Bosses", "ALL", false, "");
        shot("dark-day-mounts-nightmare", "Dark", "Mounts", "ALL", false, "nightmare");
        shot("dark-day-mounts-p1", "Dark", "Mounts", "ALL", false, "");
        for (int mountPage = 1; mountPage < 4; mountPage++) {
            int target = mountPage;
            steps.add(client -> {
                set(client.currentScreen, "page", target);
                return true;
            });
            delay(8);
            capture("dark-day-mounts-p" + (mountPage + 1));
        }
        shot("light-day-neon", "Light", "Neon Signs", "ALL", false, "");
        hoverFirstTile();
        capture("light-day-tooltip");
        shot("dark-day-tooltip", "Dark", "Bosses", "ALL", false, "");
        hoverFirstTile();
        capture("dark-day-tooltip");
        close();
        command("time set midnight");
        delay(40);
        openLog();
        for (String theme : new String[] {"Light", "Mid", "Dark"}) {
            shot(theme.toLowerCase() + "-night-everything", theme, "Everything", "ALL", true, "");
        }
        close();
        command("time set noon");
        delay(40);
        steps.add(client -> {
            for (int slot = 0; slot < 9; slot++) {
                if (Registries.ITEM.getId(client.player.getInventory().getStack(slot).getItem()).getPath()
                        .equals("collection_log")) {
                    client.player.getInventory().selectedSlot = slot;
                }
            }
            client.player.setPitch(10.0F);
            client.setScreen(new InventoryScreen(client.player));
            return true;
        });
        delay(20);
        capture("book-slot");
        close();
        delay(30);
        capture("book-held");
        steps.add(client -> {
            client.player.dropSelectedItem(true);
            return true;
        });
        delay(15);
        steps.add(client -> {
            for (Entity entity : client.world.getEntities()) {
                if (entity instanceof ItemEntity item && Registries.ITEM.getId(item.getStack().getItem()).getPath()
                        .equals("collection_log")) {
                    client.player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, item.getPos());
                    return true;
                }
            }
            return false;
        });
        delay(5);
        capture("book-dropped");
        steps.add(client -> {
            client.setScreen(null);
            Files.writeString(client.runDirectory.toPath().resolve("screenshots/cl-shots-done.txt"), "done\n");
            return true;
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        if (index >= steps.size() || client.player == null || client.world == null) return;
        if (wait > 0) {
            wait--;
            return;
        }
        try {
            if (steps.get(index).run(client)) index++;
        } catch (Exception failure) {
            throw new IllegalStateException("Collection Log shot step " + index + " failed", failure);
        }
    }

    private void delay(int ticks) {
        steps.add(client -> {
            wait = ticks;
            return true;
        });
    }

    private void command(String command) {
        steps.add(client -> {
            client.player.networkHandler.sendChatCommand(command);
            wait = 20;
            return true;
        });
    }

    private void openLog() {
        command("log");
        steps.add(client -> {
            for (int slot = 0; slot < 9; slot++) {
                if (Registries.ITEM.getId(client.player.getInventory().getStack(slot).getItem()).getPath()
                        .equals("collection_log")) {
                    client.player.getInventory().selectedSlot = slot;
                    client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                    return true;
                }
            }
            return false;
        });
        steps.add(client -> client.currentScreen instanceof CollectionLogScreen);
        delay(20);
    }

    // Hovers the first grid tile so the themed tooltip is captured.
    private void hoverFirstTile() {
        steps.add(client -> {
            if (!(client.currentScreen instanceof CollectionLogScreen screen)) return false;
            float originX = ((Number)field("originX").get(screen)).floatValue();
            float originY = ((Number)field("originY").get(screen)).floatValue();
            float scale = ((Number)field("scale").get(screen)).floatValue();
            double factor = client.getWindow().getScaleFactor();
            GLFW.glfwSetCursorPos(client.getWindow().getHandle(), (originX + 210 * scale) * factor,
                (originY + 150 * scale) * factor);
            return true;
        });
        delay(8);
    }

    private void close() {
        steps.add(client -> {
            client.setScreen(null);
            return true;
        });
    }

    private void shot(String name, String theme, String tab, String filter, boolean global, String query) {
        steps.add(client -> {
            if (!(client.currentScreen instanceof CollectionLogScreen screen)) return false;
            GLFW.glfwSetCursorPos(client.getWindow().getHandle(), 2.0, 2.0);
            set(screen, "theme", theme);
            set(screen, "selectedCategory", tab);
            set(screen, "filter", CollectionLogData.Filter.valueOf(filter));
            set(screen, "globalSearch", global);
            set(screen, "page", 0);
            StringBuilder search = (StringBuilder) field("query").get(screen);
            search.setLength(0);
            search.append(query);
            return true;
        });
        delay(8);
        capture(name);
    }

    private void capture(String name) {
        steps.add(client -> {
            ScreenshotRecorder.saveScreenshot(client.runDirectory, "cl-" + name + ".png", client.getFramebuffer(),
                message -> {});
            wait = 5;
            return true;
        });
    }

    private static void set(Object target, String name, Object value) throws ReflectiveOperationException {
        field(name).set(target, value);
    }

    private static Field field(String name) throws NoSuchFieldException {
        Field field = CollectionLogScreen.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static String slug(String tab) {
        return tab.toLowerCase().replace(' ', '-');
    }
}
