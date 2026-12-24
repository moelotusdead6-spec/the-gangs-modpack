package com.elysium.goldclaimclient;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class CollectionLogScreen extends Screen {
    private static final int COLUMNS = 6;
    private static final int ROWS = 4;
    private static final int PAGE_SIZE = COLUMNS * ROWS;
    // Everything is laid out on a fixed design canvas, then scaled as a whole (see init()).
    private static final int DESIGN_WIDTH = 640;
    private static final int DESIGN_HEIGHT = 400;
    private static final Identifier GRAIN = new Identifier("goldclaim", "textures/gui/collection_log/grain.png");
    private static final Identifier SEAL = new Identifier("goldclaim", "textures/gui/collection_log/seal.png");
    private static final String[] THEMES = {"Light", "Mid", "Dark"};
    private static final Logger LOGGER = LoggerFactory.getLogger("GoldClaim/CollectionLog");
    private static final Set<String> FAILED_ICONS = new HashSet<>();
    private static final Map<String, LivingEntity> PREVIEWS = new HashMap<>();
    // Boss icons are rendered once into a still image: colour for killed bosses, an alpha-only mask for silhouettes.
    private static final Map<String, Identifier[]> BOSS_SNAPSHOTS = new HashMap<>();
    private static final int SNAPSHOT_SIZE = 192;
    private static final Set<String> MOUNT_TEXTURE_FIXES = new HashSet<>();
    private static final String[] FILTER_LABELS = {"All", "Owned", "Missing"};

    private static final int TAB_X = 24;
    private static final int TAB_Y = 108;
    private static final int TAB_WIDTH = 140;
    private static final int TAB_HEIGHT = 28;
    private static final int TAB_STEP = 32;
    private static final int GRID_X = 180;
    private static final int GRID_Y = 124;
    private static final int GRID_WIDTH = 436;
    private static final int GAP = 5;
    private static final int TILE_WIDTH = (GRID_WIDTH - GAP * (COLUMNS - 1)) / COLUMNS;
    private static final int TILE_HEIGHT = 53;
    private static final int SEARCH_X = 380;
    private static final int SEARCH_Y = 100;
    private static final int SEARCH_WIDTH = 154;
    private static final int SCOPE_X = 538;
    private static final int SCOPE_WIDTH = 78;
    private static final int CONTROL_Y = 362;
    private static final int PREV_X = GRID_X;
    private static final int NEXT_X = GRID_X + GRID_WIDTH - 56;
    private static final int THEME_X = 24;
    private static final int THEME_Y = 34;

    private record Palette(int wood, int leather, int stitch, int paper, int tileOwned, int tileMissing,
        int line, int brass, int ink, int inkSoft, int accent, int selectedTab, int selectedInk,
        int missingName, int silhouette, int seal) {}

    private static final Palette LIGHT = new Palette(0xFF2A1D14, 0xFF5E3B26, 0xFFE8D3A6, 0xFFE9D3A4,
        0xFFF2E2B8, 0xFFDCC593, 0xFF9A7650, 0xFFB48A4A, 0xFF2E2116, 0xFF5A4532, 0xFF5B2F96, 0xFF7A4A2E,
        0xFFF6E7C4, 0xFF6E5A44, 0xFF3A2C20, 0xFFC8B4E8);
    private static final Palette MID = new Palette(0xFF1E1611, 0xFF2A1F18, 0xFFC9A57A, 0xFF3B2E24,
        0xFF4A3A2C, 0xFF35291F, 0xFF8C6A45, 0xFFC8954E, 0xFFF0DFB8, 0xFFCDB894, 0xFF7B4DFF, 0xFF5C3E24,
        0xFFF6E7C4, 0xFF97846A, 0xFF17110D, 0xFFFFFFFF);
    private static final Palette DARK = new Palette(0xFF0D0A08, 0xFF15110E, 0xFF8C7252, 0xFF1C1713,
        0xFF2A221B, 0xFF1E1914, 0xFF5E4A33, 0xFFA87C45, 0xFFEFDDB4, 0xFFB9A585, 0xFF8E5CFF, 0xFF33261A,
        0xFFF6E7C4, 0xFF8A7860, 0xFF080605, 0xFFFFFFFF);

    private final CollectionLogData data;
    private final List<String> categories = tabs();
    private final StringBuilder query = new StringBuilder();
    private boolean searchFocused;
    private String selectedCategory;
    private String theme;
    private CollectionLogData.Filter filter = CollectionLogData.Filter.ALL;
    private boolean globalSearch = true;
    private int page;
    private float scale = 1.0F;
    private float originX;
    private float originY;

    CollectionLogScreen(CollectionLogData data) {
        super(Text.literal("Collection Log"));
        this.data = data;
        this.selectedCategory = categories.contains(data.initialCategory())
            ? data.initialCategory() : categories.get(0);
        this.theme = List.of(THEMES).contains(data.theme()) ? data.theme() : "Mid";
        this.page = Math.max(0, data.initialPage() - 1);
    }

    private static List<String> tabs() {
        List<String> tabs = new ArrayList<>();
        tabs.add(CollectionLogData.EVERYTHING);
        tabs.addAll(GoldClaimClient.CATEGORY_ORDER);
        return List.copyOf(tabs);
    }

    @Override
    protected void init() {
        float fit = Math.min(1.0F, Math.min((this.width - 8) / (float)DESIGN_WIDTH,
            (this.height - 8) / (float)DESIGN_HEIGHT));
        // Prefer a scale that maps one design unit to a whole number of physical pixels so text stays crisp.
        double guiScale = this.client == null ? 1.0 : this.client.getWindow().getScaleFactor();
        double physical = Math.floor(guiScale * fit);
        this.scale = physical >= 1.0 ? (float)(physical / guiScale) : fit;
        this.originX = (this.width - DESIGN_WIDTH * this.scale) / 2.0F;
        this.originY = (this.height - DESIGN_HEIGHT * this.scale) / 2.0F;
        this.page = Math.min(this.page, pageCount(this.visibleEntries().size()) - 1);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Palette colors = palette();
        // The world stays visible around the log; only the book itself is drawn.
        int x = designX(mouseX);
        int y = designY(mouseY);
        List<CollectionLogData.Visible> entries = this.visibleEntries();

        context.getMatrices().push();
        context.getMatrices().translate(this.originX, this.originY, 0);
        context.getMatrices().scale(this.scale, this.scale, 1.0F);
        renderBinding(context, colors);
        renderHeader(context, colors, x, y);
        renderCategories(context, colors, x, y);
        renderSearch(context, colors, x, y);
        CollectionLogData.Visible hovered = renderGrid(context, colors, entries, x, y);
        renderControls(context, colors, entries.size(), x, y);
        context.getMatrices().pop();

        if (hovered != null) renderTooltip(context, colors, hovered, mouseX, mouseY);
    }

    // The tooltip is drawn on the theme's own paper so Light reads as a light card, not the vanilla dark box.
    private void renderTooltip(DrawContext context, Palette colors, CollectionLogData.Visible hovered,
            int mouseX, int mouseY) {
        boolean owned = hovered.entry().owned();
        boolean lightPaper = luminance(colors.paper()) > 0.5F;
        List<Text> lines = List.of(
            Text.literal(hovered.entry().name()).formatted(Formatting.BOLD),
            Text.literal(hovered.category()),
            Text.literal(owned ? "\u2714 In your log" : "\u2716 Still out there"),
            Text.literal(description(hovered.category())).formatted(Formatting.ITALIC));
        int[] lineColors = {
            owned ? colors.ink() : colors.inkSoft(),
            colors.inkSoft(),
            owned ? (lightPaper ? 0xFF2E6B2E : 0xFF7FD67F) : (lightPaper ? 0xFF9E2B2B : 0xFFE07A7A),
            colors.inkSoft()};
        int width = 0;
        for (Text line : lines) width = Math.max(width, this.textRenderer.getWidth(line));
        int height = lines.size() * 10 + 2;
        int x = mouseX + 12;
        int y = mouseY - 12;
        if (x + width + 6 > this.width) x = Math.max(4, mouseX - 16 - width);
        y = Math.max(4, Math.min(y, this.height - height - 6));
        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 400);
        roundRect(context, x - 4, y - 4, width + 8, height + 6, colors.brass());
        roundRect(context, x - 3, y - 3, width + 6, height + 4, colors.paper());
        for (int index = 0; index < lines.size(); index++) {
            context.drawText(this.textRenderer, lines.get(index), x, y + index * 10 + (index > 0 ? 2 : 0),
                lineColors[index], false);
        }
        context.getMatrices().pop();
    }

    private static float luminance(int color) {
        return 0.2126F * r(color) + 0.7152F * g(color) + 0.0722F * b(color);
    }

    /** Never rounds up to a false milestone: 15 / 2407 reads 0.62%, never 0% or 1%. */
    static String percent(int owned, int total) {
        if (total <= 0 || owned <= 0) return "0";
        if (owned >= total) return "100";
        double percent = owned * 100.0 / total;
        if (percent < 0.01) return "<0.01";
        if (percent < 1.0) return String.format(Locale.ROOT, "%.2f", Math.floor(percent * 100.0) / 100.0);
        if (percent < 10.0) return String.format(Locale.ROOT, "%.1f", Math.floor(percent * 10.0) / 10.0);
        return Long.toString((long)Math.floor(percent));
    }

    private void renderBinding(DrawContext context, Palette colors) {
        roundRect(context, -2, -2, DESIGN_WIDTH + 4, DESIGN_HEIGHT + 4, 0x90000000);
        roundRect(context, 0, 0, DESIGN_WIDTH, DESIGN_HEIGHT, darken(colors.leather(), 0.6F));
        roundRect(context, 1, 1, DESIGN_WIDTH - 2, DESIGN_HEIGHT - 2, colors.leather());
        tileGrain(context, 1, 1, DESIGN_WIDTH - 2, DESIGN_HEIGHT - 2);
        for (int dash = 10; dash < DESIGN_WIDTH - 14; dash += 13) {
            context.fill(dash, 5, dash + 8, 6, colors.stitch());
            context.fill(dash, DESIGN_HEIGHT - 6, dash + 8, DESIGN_HEIGHT - 5, colors.stitch());
        }
        for (int dash = 10; dash < DESIGN_HEIGHT - 14; dash += 13) {
            context.fill(5, dash, 6, dash + 8, colors.stitch());
            context.fill(DESIGN_WIDTH - 6, dash, DESIGN_WIDTH - 5, dash + 8, colors.stitch());
        }
        roundRect(context, 11, 11, DESIGN_WIDTH - 22, DESIGN_HEIGHT - 22, darken(colors.paper(), 0.7F));
        roundRect(context, 12, 12, DESIGN_WIDTH - 24, DESIGN_HEIGHT - 24, colors.paper());
        tileGrain(context, 12, 12, DESIGN_WIDTH - 24, DESIGN_HEIGHT - 24);
        // Book gutter between the two pages.
        int gutter = DESIGN_WIDTH / 2;
        context.fill(gutter - 2, 12, gutter + 1, DESIGN_HEIGHT - 12, darken(colors.paper(), 0.75F));
        context.fill(gutter + 1, 12, gutter + 2, DESIGN_HEIGHT - 12, lighten(colors.paper(), 0.12F));

        int ribbonX = DESIGN_WIDTH - 72;
        context.fill(ribbonX, 12, ribbonX + 14, 50, colors.accent());
        context.fill(ribbonX + 2, 12, ribbonX + 4, 50, lighten(colors.accent(), 0.2F));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        context.setShaderColor(r(colors.seal()), g(colors.seal()), b(colors.seal()), 1.0F);
        context.drawTexture(SEAL, ribbonX - 18, 34, 50, 50, 0, 0, 128, 128, 128, 128);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private void tileGrain(DrawContext context, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int tileY = 0; tileY < height; tileY += 128) {
            for (int tileX = 0; tileX < width; tileX += 128) {
                context.drawTexture(GRAIN, x + tileX, y + tileY, 0, 0,
                    Math.min(128, width - tileX), Math.min(128, height - tileY), 128, 128);
            }
        }
        RenderSystem.disableBlend();
    }

    private void renderHeader(DrawContext context, Palette colors, int mouseX, int mouseY) {
        int center = DESIGN_WIDTH / 2;
        context.getMatrices().push();
        context.getMatrices().translate(center, 20, 0);
        context.getMatrices().scale(3.0F, 3.0F, 1.0F);
        Text title = Text.literal("Collection Log").formatted(Formatting.BOLD);
        context.drawText(this.textRenderer, title, -this.textRenderer.getWidth(title) / 2, 0, colors.ink(), false);
        context.getMatrices().pop();

        context.fill(center - 92, 50, center - 7, 51, colors.brass());
        context.fill(center + 7, 50, center + 92, 51, colors.brass());
        context.fill(center - 2, 48, center + 2, 53, colors.brass());
        context.fill(center - 3, 49, center + 3, 52, colors.brass());
        centered(context, Text.literal("Collect Everything  \u00B7  owned vs. still out there"),
            center, 57, colors.inkSoft());

        int total = this.data.categories().values().stream().mapToInt(CollectionLogData.Category::total).sum();
        int owned = this.data.categories().values().stream().mapToInt(CollectionLogData.Category::ownedCount).sum();
        int barX = center - 110;
        int barWidth = 220;
        int barY = 72;
        roundRect(context, barX, barY, barWidth, 13, colors.brass());
        roundRect(context, barX + 1, barY + 1, barWidth - 2, 11, darken(colors.leather(), 0.8F));
        int fill = total == 0 ? 0 : (int)Math.round((barWidth - 4) * (double)owned / total);
        if (fill > 0) roundRect(context, barX + 2, barY + 2, fill, 9, colors.accent());
        roundRect(context, barX - 5, barY + 1, 8, 11, colors.brass());
        roundRect(context, barX + barWidth - 3, barY + 1, 8, 11, colors.brass());
        centered(context, Text.literal("OVERALL  " + percent(owned, total) + "%").formatted(Formatting.BOLD),
            center, barY + 3, 0xFFF6E7C4);
        centered(context, Text.literal(owned + " / " + total + " logged"), center, barY + 16, colors.inkSoft());

        context.drawText(this.textRenderer, Text.literal("Theme"), THEME_X, THEME_Y - 12, colors.inkSoft(), false);
        for (int index = 0; index < THEMES.length; index++) {
            int chipX = THEME_X + index * 38;
            boolean selected = THEMES[index].equals(this.theme);
            boolean hovered = inside(mouseX, mouseY, chipX, THEME_Y, 35, 13);
            roundRect(context, chipX, THEME_Y, 35, 13, selected || hovered ? colors.brass() : colors.line());
            roundRect(context, chipX + 1, THEME_Y + 1, 33, 11, selected ? colors.selectedTab() : colors.tileMissing());
            fitted(context, Text.literal(THEMES[index]), chipX + 17, THEME_Y + 3, 31,
                selected ? colors.selectedInk() : colors.ink(), true);
        }
    }

    private void renderCategories(DrawContext context, Palette colors, int mouseX, int mouseY) {
        for (int index = 0; index < this.categories.size(); index++) {
            String categoryName = this.categories.get(index);
            int tabY = TAB_Y + index * TAB_STEP;
            boolean selected = categoryName.equals(this.selectedCategory);
            boolean hovered = inside(mouseX, mouseY, TAB_X, tabY, TAB_WIDTH, TAB_HEIGHT);
            roundRect(context, TAB_X, tabY, TAB_WIDTH, TAB_HEIGHT, selected || hovered ? colors.brass() : colors.line());
            roundRect(context, TAB_X + 1, tabY + 1, TAB_WIDTH - 2, TAB_HEIGHT - 2,
                selected ? colors.selectedTab() : colors.tileMissing());
            if (selected) context.fill(TAB_X + 1, tabY + 4, TAB_X + 5, tabY + TAB_HEIGHT - 4, colors.accent());
            fitted(context, Text.literal(categoryName).formatted(Formatting.BOLD), TAB_X + 10, tabY + 4,
                TAB_WIDTH - 16, selected ? colors.selectedInk() : colors.ink(), false);
            int total = 0;
            int owned = 0;
            for (var entry : this.data.categories().entrySet()) {
                if (!categoryName.equals(CollectionLogData.EVERYTHING) && !categoryName.equals(entry.getKey())) continue;
                total += entry.getValue().total();
                owned += entry.getValue().ownedCount();
            }
            context.drawText(this.textRenderer, Text.literal(owned + " / " + total), TAB_X + 10, tabY + 16,
                selected ? colors.selectedInk() : colors.inkSoft(), false);
        }
    }

    private void renderSearch(DrawContext context, Palette colors, int mouseX, int mouseY) {
        String heading = this.query.isEmpty() || !this.globalSearch ? this.selectedCategory : "Search results";
        context.getMatrices().push();
        context.getMatrices().translate(GRID_X, 102, 0);
        context.getMatrices().scale(2.0F, 2.0F, 1.0F);
        context.drawText(this.textRenderer, Text.literal(this.textRenderer.trimToWidth(heading, 98))
            .formatted(Formatting.BOLD), 0, 0, colors.ink(), false);
        context.getMatrices().pop();

        boolean hovered = inside(mouseX, mouseY, SEARCH_X, SEARCH_Y, SEARCH_WIDTH, 16);
        roundRect(context, SEARCH_X, SEARCH_Y, SEARCH_WIDTH, 16,
            this.searchFocused || hovered ? colors.brass() : colors.line());
        roundRect(context, SEARCH_X + 1, SEARCH_Y + 1, SEARCH_WIDTH - 2, 14, colors.tileOwned());
        context.drawText(this.textRenderer, Text.literal("\u2315"), SEARCH_X + 4, SEARCH_Y + 4, colors.inkSoft(), false);
        int textX = SEARCH_X + 14;
        int textWidth = SEARCH_WIDTH - 35;
        if (this.query.isEmpty() && !this.searchFocused) {
            context.drawText(this.textRenderer, Text.literal("Search the log").formatted(Formatting.ITALIC),
                textX, SEARCH_Y + 4, colors.inkSoft(), false);
        } else {
            String shown = this.query.toString();
            while (this.textRenderer.getWidth(shown) > textWidth - 4 && !shown.isEmpty()) {
                shown = shown.substring(1);
            }
            context.drawText(this.textRenderer, Text.literal(shown), textX, SEARCH_Y + 4, colors.ink(), false);
            if (this.searchFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                int caretX = textX + this.textRenderer.getWidth(shown);
                context.fill(caretX, SEARCH_Y + 3, caretX + 1, SEARCH_Y + 13, colors.ink());
            }
        }
        boolean clearHovered = inside(mouseX, mouseY, SEARCH_X + SEARCH_WIDTH - 15, SEARCH_Y, 14, 16);
        centered(context, Text.literal("\u00D7"), SEARCH_X + SEARCH_WIDTH - 8, SEARCH_Y + 4,
            clearHovered ? colors.accent() : colors.inkSoft());
        drawButton(context, colors, SCOPE_X, SEARCH_Y, SCOPE_WIDTH, 16,
            this.globalSearch ? "Everywhere" : "This category", mouseX, mouseY);
    }

    private CollectionLogData.Visible renderGrid(DrawContext context, Palette colors,
            List<CollectionLogData.Visible> entries, int mouseX, int mouseY) {
        CollectionLogData.Visible hovered = null;
        if (entries.isEmpty()) {
            centered(context, Text.literal("No matching entries").formatted(Formatting.ITALIC),
                GRID_X + GRID_WIDTH / 2, GRID_Y + 100, colors.inkSoft());
        }
        int start = this.page * PAGE_SIZE;
        for (int slot = 0; slot < PAGE_SIZE; slot++) {
            int x = GRID_X + (slot % COLUMNS) * (TILE_WIDTH + GAP);
            int y = GRID_Y + (slot / COLUMNS) * (TILE_HEIGHT + GAP);
            CollectionLogData.Visible display = start + slot < entries.size() ? entries.get(start + slot) : null;
            boolean owned = display != null && display.entry().owned();
            boolean over = display != null && inside(mouseX, mouseY, x, y, TILE_WIDTH, TILE_HEIGHT);
            if (over) hovered = display;
            roundRect(context, x, y, TILE_WIDTH, TILE_HEIGHT, over ? colors.brass() : colors.line());
            roundRect(context, x + 1, y + 1, TILE_WIDTH - 2, TILE_HEIGHT - 2,
                owned ? colors.tileOwned() : colors.tileMissing());
            context.fill(x + 3, y + 3, x + 5, y + 5, colors.brass());
            if (display == null) continue;

            context.getMatrices().push();
            context.getMatrices().translate(x + (TILE_WIDTH - 32) / 2.0F, y + 4, 0);
            context.getMatrices().scale(2.0F, 2.0F, 1.0F);
            // Snapshots render offscreen, so they must be taken before this tile's scissor and silhouette tint apply.
            if ("Bosses".equals(display.category())) bossSnapshot(context, display.entry().id());
            if (!owned) {
                // Missing entries render as a dark silhouette of the real item, RuneScape-log style.
                context.setShaderColor(r(colors.silhouette()), g(colors.silhouette()), b(colors.silhouette()), 1.0F);
            }
            // Entity models can be larger than their hitbox (wings, tails); keep every icon inside its own tile.
            context.enableScissor(screenX(x + 1), screenY(y + 1),
                screenX(x + TILE_WIDTH - 1), screenY(y + TILE_HEIGHT - 1));
            if (!drawIcon(context, display)) {
                context.fill(2, 2, 14, 14, colors.silhouette() | 0xFF000000);
                context.drawText(this.textRenderer, Text.literal("?"), 6, 4, colors.inkSoft(), false);
            }
            context.disableScissor();
            context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            context.getMatrices().pop();

            context.getMatrices().push();
            context.getMatrices().translate(0, 0, 200);
            Text name = Text.literal(trim(display.entry().name(), TILE_WIDTH - 6))
                .formatted(owned ? Formatting.BOLD : Formatting.ITALIC);
            centered(context, name, x + TILE_WIDTH / 2, y + TILE_HEIGHT - 12,
                owned ? colors.ink() : colors.missingName());
            context.getMatrices().pop();
        }
        return hovered;
    }

    private void renderControls(DrawContext context, Palette colors, int entryCount, int mouseX, int mouseY) {
        drawButton(context, colors, PREV_X, CONTROL_Y, 56, 16, "\u25C0 Prev", mouseX, mouseY);
        drawButton(context, colors, NEXT_X, CONTROL_Y, 56, 16, "Next \u25B6", mouseX, mouseY);
        int x = filterStart();
        for (int index = 0; index < FILTER_LABELS.length; index++) {
            int width = this.textRenderer.getWidth(FILTER_LABELS[index]);
            boolean selected = this.filter == CollectionLogData.Filter.values()[index];
            boolean hovered = inside(mouseX, mouseY, x - 2, CONTROL_Y, width + 4, 16);
            context.drawText(this.textRenderer, Text.literal(FILTER_LABELS[index]), x, CONTROL_Y + 4,
                selected || hovered ? colors.ink() : colors.inkSoft(), false);
            if (selected) context.fill(x, CONTROL_Y + 14, x + width, CONTROL_Y + 16, colors.accent());
            if (index < FILTER_LABELS.length - 1) {
                context.drawText(this.textRenderer, Text.literal("\u00B7"), x + width + 5, CONTROL_Y + 4,
                    colors.inkSoft(), false);
            }
            x += width + 14;
        }
        Text pageText = Text.literal("Page " + (this.page + 1) + " / " + pageCount(entryCount));
        context.drawText(this.textRenderer, pageText, NEXT_X - 8 - this.textRenderer.getWidth(pageText),
            CONTROL_Y + 4, colors.inkSoft(), false);
    }

    private int filterStart() {
        int width = 28;
        for (String label : FILTER_LABELS) width += this.textRenderer.getWidth(label);
        return GRID_X + 72 + (GRID_WIDTH - 72 - 140 - width) / 2;
    }

    private void drawButton(DrawContext context, Palette colors, int x, int y, int width, int height,
            String label, int mouseX, int mouseY) {
        boolean hovered = inside(mouseX, mouseY, x, y, width, height);
        roundRect(context, x, y, width, height, hovered ? colors.brass() : colors.line());
        roundRect(context, x + 1, y + 1, width - 2, height - 2, hovered ? colors.selectedTab() : colors.tileOwned());
        fitted(context, Text.literal(label).formatted(Formatting.BOLD), x + width / 2, y + (height - 8) / 2,
            width - 6, hovered ? colors.selectedInk() : colors.ink(), true);
    }

    // Labels shrink (never overflow) to fit their box at every theme and GUI scale.
    private void fitted(DrawContext context, Text text, int x, int y, int maxWidth, int color, boolean center) {
        int width = this.textRenderer.getWidth(text);
        if (width <= maxWidth) {
            context.drawText(this.textRenderer, text, center ? x - width / 2 : x, y, color, false);
            return;
        }
        float shrink = maxWidth / (float)width;
        context.getMatrices().push();
        context.getMatrices().translate(x, y + 8 * (1.0F - shrink) / 2.0F, 0);
        context.getMatrices().scale(shrink, shrink, 1.0F);
        context.drawText(this.textRenderer, text, center ? -width / 2 : 0, 0, color, false);
        context.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double rawX, double rawY, int button) {
        if (button != 0) return super.mouseClicked(rawX, rawY, button);
        int x = designX(rawX);
        int y = designY(rawY);
        if (inside(x, y, SEARCH_X + SEARCH_WIDTH - 15, SEARCH_Y, 14, 16)) {
            this.query.setLength(0);
            this.page = 0;
            this.searchFocused = true;
            return true;
        }
        this.searchFocused = inside(x, y, SEARCH_X, SEARCH_Y, SEARCH_WIDTH, 16);
        if (this.searchFocused) return true;
        for (int index = 0; index < THEMES.length; index++) {
            if (inside(x, y, THEME_X + index * 38, THEME_Y, 35, 13)) {
                if (!THEMES[index].equals(this.theme)) {
                    this.theme = THEMES[index];
                    GoldClaimClient.sendTheme(this.theme);
                }
                return true;
            }
        }
        for (int index = 0; index < this.categories.size(); index++) {
            if (inside(x, y, TAB_X, TAB_Y + index * TAB_STEP, TAB_WIDTH, TAB_HEIGHT)) {
                this.selectedCategory = this.categories.get(index);
                this.page = 0;
                return true;
            }
        }
        if (inside(x, y, SCOPE_X, SEARCH_Y, SCOPE_WIDTH, 16)) {
            this.globalSearch = !this.globalSearch;
            this.page = 0;
            return true;
        }
        int filterX = filterStart();
        for (int index = 0; index < FILTER_LABELS.length; index++) {
            int width = this.textRenderer.getWidth(FILTER_LABELS[index]);
            if (inside(x, y, filterX - 2, CONTROL_Y, width + 4, 16)) {
                this.filter = CollectionLogData.Filter.values()[index];
                this.page = 0;
                return true;
            }
            filterX += width + 14;
        }
        if (inside(x, y, PREV_X, CONTROL_Y, 56, 16)) {
            turnPage(-1);
            return true;
        }
        if (inside(x, y, NEXT_X, CONTROL_Y, 56, 16)) {
            turnPage(1);
            return true;
        }
        return super.mouseClicked(rawX, rawY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        turnPage(amount > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        if (!this.searchFocused || this.query.length() >= 48 || Character.isISOControl(character)) {
            return super.charTyped(character, modifiers);
        }
        this.query.append(character);
        this.page = 0;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE && !this.query.isEmpty()) {
                this.query.setLength(0);
                this.page = 0;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                this.searchFocused = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!this.query.isEmpty()) {
                    if (Screen.hasControlDown()) this.query.setLength(0);
                    else this.query.deleteCharAt(this.query.length() - 1);
                    this.page = 0;
                }
                return true;
            }
            if (Screen.isPaste(keyCode) && this.client != null) {
                String clip = this.client.keyboard.getClipboard().replaceAll("\\p{Cntrl}", "");
                this.query.append(clip, 0, Math.min(clip.length(), 48 - this.query.length()));
                this.page = 0;
                return true;
            }
            // Swallow other keys (such as the inventory key) while typing.
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            turnPage(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            turnPage(1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void turnPage(int direction) {
        int pages = pageCount(this.visibleEntries().size());
        this.page = Math.max(0, Math.min(pages - 1, this.page + direction));
    }

    private List<CollectionLogData.Visible> visibleEntries() {
        return this.data.visible(GoldClaimClient.CATEGORY_ORDER, this.selectedCategory, this.query.toString(),
            this.globalSearch, this.filter);
    }

    private static int pageCount(int entries) {
        return Math.max(1, (entries + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    // A third-party item renderer can throw for one entry (e.g. a missing model); that must never take the client
    // down. Each icon renders in its own DrawContext so a failure cannot leave the screen's matrix stack unbalanced.
    private boolean drawIcon(DrawContext context, CollectionLogData.Visible display) {
        String key = display.category() + "/" + display.entry().id();
        if (FAILED_ICONS.contains(key)) return false;
        DrawContext isolated = new DrawContext(this.client, this.client.getBufferBuilders().getEntityVertexConsumers());
        isolated.getMatrices().multiplyPositionMatrix(context.getMatrices().peek().getPositionMatrix());
        try {
            boolean drawn = switch (display.category()) {
                case "Plushies", "Large Plushies" -> drawStack(isolated, plushieStack(display.entry().id()));
                case "Cosmetics" -> drawCosmetic(isolated, display.entry().id());
                case "Mounts" -> drawMount(isolated, display.entry().id());
                case "Bosses" -> drawBoss(isolated, display.entry().id(), display.entry().owned());
                case "Neon Signs" -> drawNeon(isolated, registeredStack(display.entry().id()));
                default -> drawStack(isolated, registeredStack(display.entry().id()));
            };
            if (!drawn) missingSprite(key);
            return drawn;
        } catch (RuntimeException failure) {
            FAILED_ICONS.add(key);
            LOGGER.warn("Collection Log icon {} failed to render; drawing a placeholder instead.", key, failure);
            return false;
        }
    }

    private static void missingSprite(String key) {
        if (FAILED_ICONS.add(key)) LOGGER.warn("Collection Log entry {} has no sprite available on this client.", key);
    }

    private static boolean drawStack(DrawContext context, ItemStack stack) {
        if (stack.isEmpty()) return false;
        context.drawItem(stack, 0, 0);
        return true;
    }

    private static ItemStack registeredStack(String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        return id != null && Registries.ITEM.containsId(id) ? new ItemStack(Registries.ITEM.get(id)) : ItemStack.EMPTY;
    }

    // Gangs Plushies entries are bare roster ids rendered from NBT; other mods' plushies are namespaced item ids.
    static boolean isItemPlushie(String id) {
        return id.indexOf(':') > 0;
    }

    private static ItemStack plushieStack(String id) {
        return isItemPlushie(id) ? registeredStack(id) : PlushieIcons.stack(id);
    }

    // Wardrobe model cosmetics have no item, so they use sprites baked from each cosmetic's own model.
    private boolean drawCosmetic(DrawContext context, String rewardId) {
        Identifier id = Identifier.tryParse(rewardId);
        if (id == null || !"gangscosmetics".equals(id.getNamespace())) return drawStack(context, registeredStack(rewardId));
        Identifier sprite = new Identifier("goldclaim", "textures/gui/collection_log/cosmetics/" + id.getPath() + ".png");
        if (this.client.getResourceManager().getResource(sprite).isEmpty()) return false;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        context.drawTexture(sprite, 0, 0, 16, 16, 0, 0, 32, 32, 32, 32);
        RenderSystem.disableBlend();
        return true;
    }

    // Neon sign item models are a 48x48 wall panel that overflows any slot; draw the sign art flat and whole instead.
    private boolean drawNeon(DrawContext context, ItemStack stack) {
        if (stack.isEmpty()) return false;
        Sprite art = this.client.getItemRenderer().getModels().getModel(stack).getParticleSprite();
        if (art == null || MissingSprite.getMissingSpriteId().equals(art.getContents().getId())) {
            return drawStack(context, stack);
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        context.drawSprite(1, 1, 0, 14, 14, art);
        RenderSystem.disableBlend();
        return true;
    }

    private boolean drawBoss(DrawContext context, String entryId, boolean owned) {
        Identifier[] snapshot = BOSS_SNAPSHOTS.get(bossModel(entryId));
        if (snapshot == null || snapshot.length == 0) return false;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        context.drawTexture(owned ? snapshot[0] : snapshot[1], -8, -8, 100, 0.0F, 0.0F, 32, 32, 32, 32);
        RenderSystem.disableBlend();
        return true;
    }

    /** Brutal Bosses entries are "<base mob>#<boss type>" and use their base mob's model. */
    static String bossModel(String entryId) {
        int split = entryId.indexOf('#');
        return split < 0 ? entryId : entryId.substring(0, split);
    }

    /**
     * Renders the boss model once, offscreen, into a 32x32-unit still covering the icon box plus an 8-unit margin.
     * A still image cannot animate, and the alpha-only mask cannot leak emissive or custom-shader colour.
     */
    private void bossSnapshot(DrawContext context, String entryId) {
        String entityId = bossModel(entryId);
        if (BOSS_SNAPSHOTS.containsKey(entityId)) return;
        BOSS_SNAPSHOTS.put(entityId, new Identifier[0]);
        context.draw();
        Matrix4f projection = RenderSystem.getProjectionMatrix();
        VertexSorter sorting = RenderSystem.getVertexSorting();
        SimpleFramebuffer target = new SimpleFramebuffer(SNAPSHOT_SIZE, SNAPSHOT_SIZE, true, MinecraftClient.IS_SYSTEM_MAC);
        NativeImage color = new NativeImage(SNAPSHOT_SIZE, SNAPSHOT_SIZE, false);
        boolean drawn = false;
        try {
            target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            target.clear(MinecraftClient.IS_SYSTEM_MAC);
            target.beginWrite(true);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(-8.0F, 24.0F, 24.0F, -8.0F, 1000.0F, 21000.0F),
                VertexSorter.BY_Z);
            DrawContext offscreen = new DrawContext(this.client, this.client.getBufferBuilders().getEntityVertexConsumers());
            drawn = drawEntity(offscreen, entityId, null);
            offscreen.draw();
            if (drawn) {
                RenderSystem.bindTexture(target.getColorAttachment());
                color.loadFromTextureImage(0, false);
                color.mirrorVertically();
            }
        } catch (RuntimeException failure) {
            drawn = false;
            LOGGER.warn("Collection Log boss {} failed to render.", entityId, failure);
        } finally {
            RenderSystem.setProjectionMatrix(projection, sorting);
            target.delete();
            this.client.getFramebuffer().beginWrite(true);
        }
        if (!drawn) {
            color.close();
            return;
        }
        boolean visible = false;
        NativeImage mask = new NativeImage(SNAPSHOT_SIZE, SNAPSHOT_SIZE, false);
        for (int py = 0; py < SNAPSHOT_SIZE; py++) {
            for (int px = 0; px < SNAPSHOT_SIZE; px++) {
                int alpha = color.getColor(px, py) & 0xFF000000;
                visible |= alpha != 0;
                mask.setColor(px, py, alpha | 0x00FFFFFF);
            }
        }
        // A model that renders nothing (off-frame or invisible pose) would leave an empty tile; use the placeholder.
        if (!visible) {
            LOGGER.warn("Collection Log boss {} rendered an empty snapshot; drawing a placeholder instead.", entityId);
            color.close();
            mask.close();
            return;
        }
        String key = Integer.toHexString(entityId.hashCode());
        Identifier colorId = new Identifier("goldclaimclient", "collection_log/boss_" + key);
        Identifier maskId = new Identifier("goldclaimclient", "collection_log/boss_mask_" + key);
        this.client.getTextureManager().registerTexture(colorId, new NativeImageBackedTexture(color));
        this.client.getTextureManager().registerTexture(maskId, new NativeImageBackedTexture(mask));
        BOSS_SNAPSHOTS.put(entityId, new Identifier[]{colorId, maskId});
    }

    private boolean drawMount(DrawContext context, String rewardId) {
        String[] parts = rewardId.split("__", 2);
        if (parts.length != 2) return drawEntity(context, parts[0], null);
        return drawEntity(context, parts[0], mountTexture(parts[0], parts[1]));
    }

    /**
     * Gangs Mounts ids flatten each texture (".png" dropped, '/' -> '_'), so the real Variant string is recovered from
     * the mount's own texture list. Some mounts (Nightmare) store bare names their renderer extends per frame.
     */
    private String mountTexture(String entityId, String suffix) {
        List<String> textures = new ArrayList<>();
        Identifier id = Identifier.tryParse(entityId);
        if (id != null && this.client.world != null && Registries.ENTITY_TYPE.containsId(id)) {
            Entity probe = Registries.ENTITY_TYPE.get(id).create(this.client.world);
            if (probe != null) textures = textureList(probe);
        }
        String guessed = suffix + ".png";
        String resolved = null;
        boolean pngNames = textures.isEmpty();
        for (String texture : textures) {
            if (texture.endsWith(".png")) pngNames = true;
            if (texture.replace(".png", "").replace('/', '_').equals(suffix)) resolved = texture;
        }
        if (resolved == null) resolved = pngNames ? guessed : suffix;
        if (!resolved.equals(guessed) && MOUNT_TEXTURE_FIXES.add(entityId + "__" + suffix)) {
            LOGGER.info("Collection Log mount {}__{} uses texture '{}' (was '{}').", entityId, suffix, resolved, guessed);
        }
        return resolved;
    }

    @SuppressWarnings("unchecked")
    private static List<String> textureList(Entity entity) {
        for (Class<?> type = entity.getClass(); type != null && type != Entity.class; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("textures");
                field.setAccessible(true);
                if (field.get(entity) instanceof List<?> list) {
                    List<String> names = new ArrayList<>();
                    for (Object value : list) if (value instanceof String name) names.add(name);
                    return names;
                }
            } catch (NoSuchFieldException ignored) {
                // Keep walking up the hierarchy.
            } catch (ReflectiveOperationException | RuntimeException failure) {
                return List.of();
            }
        }
        return List.of();
    }

    private boolean drawEntity(DrawContext context, String entityId, String variant) {
        String cacheKey = entityId + "#" + variant;
        LivingEntity entity = PREVIEWS.get(cacheKey);
        if (entity == null) {
            Identifier id = Identifier.tryParse(entityId);
            if (id == null || this.client.world == null || !Registries.ENTITY_TYPE.containsId(id)) return false;
            if (!(Registries.ENTITY_TYPE.get(id).create(this.client.world) instanceof LivingEntity created)) return false;
            if (variant != null) {
                NbtCompound nbt = new NbtCompound();
                created.writeNbt(nbt);
                nbt.putString("Variant", variant);
                created.readNbt(nbt);
            }
            created.setYaw(0.0F);
            created.setBodyYaw(0.0F);
            created.setHeadYaw(0.0F);
            created.prevBodyYaw = 0.0F;
            created.prevHeadYaw = 0.0F;
            created.setPitch(0.0F);
            entity = created;
            PREVIEWS.put(cacheKey, entity);
            warnIfTextureMissing(created, cacheKey);
        }
        float size = 14.0F / Math.max(entity.getHeight(), entity.getWidth());
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(8.0F, 8.0F + entity.getHeight() * size / 2.0F, 100.0F);
        matrices.multiplyPositionMatrix(new Matrix4f().scaling(size, size, -size));
        matrices.multiply(new Quaternionf().rotateZ((float)Math.PI).rotateX(-0.3F).rotateY(2.5F));
        DiffuseLighting.method_34742();
        EntityRenderDispatcher dispatcher = this.client.getEntityRenderDispatcher();
        dispatcher.setRenderShadows(false);
        try {
            LivingEntity rendered = entity;
            RenderSystem.runAsFancy(() -> dispatcher.render(rendered, 0.0, 0.0, 0.0, 0.0F, 1.0F, matrices,
                context.getVertexConsumers(), LightmapTextureManager.MAX_LIGHT_COORDINATE));
            context.draw();
        } finally {
            dispatcher.setRenderShadows(true);
            matrices.pop();
            DiffuseLighting.enableGuiDepthLighting();
        }
        return true;
    }

    // Silhouettes hide pink/black missing textures, so each preview's real texture is checked once when created.
    private <T extends LivingEntity> void warnIfTextureMissing(T entity, String entry) {
        try {
            Identifier texture = this.client.getEntityRenderDispatcher().getRenderer(entity).getTexture(entity);
            if (texture != null && this.client.getResourceManager().getResource(texture).isEmpty()) {
                LOGGER.warn("Collection Log entry {} has missing texture {}.", entry, texture);
            }
        } catch (RuntimeException failure) {
            LOGGER.warn("Collection Log entry {} texture could not be checked: {}", entry, failure.toString());
        }
    }

    // Scissor rectangles ignore the matrix stack, so panel coordinates are mapped to screen space first.
    private int screenX(int panelX) {
        return Math.round(this.originX + panelX * this.scale);
    }

    private int screenY(int panelY) {
        return Math.round(this.originY + panelY * this.scale);
    }

    private static String description(String category) {
        return switch (category) {
            case "Plushies" -> "A collectible plushie.";
            case "Large Plushies" -> "An oversized display plushie.";
            case "Cosmetics" -> "A wardrobe cosmetic.";
            case "Mounts" -> "A rideable mount variant.";
            case "Neon Signs" -> "A glowing neon wall sign.";
            case "Artifacts" -> "A wearable artifact with a special power.";
            case "Bosses" -> "A world boss.";
            default -> "";
        };
    }

    private Palette palette() {
        return switch (this.theme) {
            case "Light" -> LIGHT;
            case "Dark" -> DARK;
            default -> MID;
        };
    }

    private int designX(double screenX) {
        return (int)Math.floor((screenX - this.originX) / this.scale);
    }

    private int designY(double screenY) {
        return (int)Math.floor((screenY - this.originY) / this.scale);
    }

    private void centered(DrawContext context, Text text, int centerX, int y, int color) {
        context.drawText(this.textRenderer, text, centerX - this.textRenderer.getWidth(text) / 2, y, color, false);
    }

    private static void roundRect(DrawContext context, int x, int y, int width, int height, int color) {
        context.fill(x + 1, y, x + width - 1, y + height, color);
        context.fill(x, y + 1, x + 1, y + height - 1, color);
        context.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private static boolean inside(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    private String trim(String value, int width) {
        if (this.textRenderer.getWidth(value) <= width) return value;
        return this.textRenderer.trimToWidth(value, width - this.textRenderer.getWidth("\u2026")) + "\u2026";
    }

    private static int darken(int color, float factor) {
        return 0xFF000000 | (int)(((color >> 16) & 0xFF) * factor) << 16
            | (int)(((color >> 8) & 0xFF) * factor) << 8 | (int)((color & 0xFF) * factor);
    }

    private static int lighten(int color, float amount) {
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        return 0xFF000000 | (red + (int)((255 - red) * amount)) << 16
            | (green + (int)((255 - green) * amount)) << 8 | (blue + (int)((255 - blue) * amount));
    }

    private static float r(int color) {
        return ((color >> 16) & 0xFF) / 255.0F;
    }

    private static float g(int color) {
        return ((color >> 8) & 0xFF) / 255.0F;
    }

    private static float b(int color) {
        return (color & 0xFF) / 255.0F;
    }
}
