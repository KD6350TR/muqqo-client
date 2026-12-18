package com.muqqo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.muqqo.client.SettingsScreen.accent;
import static com.muqqo.client.SettingsScreen.alpha;
import static com.muqqo.client.SettingsScreen.glow;
import static com.muqqo.client.SettingsScreen.gradientRrect;
import static com.muqqo.client.SettingsScreen.lerp;
import static com.muqqo.client.SettingsScreen.rrect;
import static com.muqqo.client.SettingsScreen.rrectLine;
import static com.muqqo.client.SettingsScreen.second;
import static com.muqqo.client.SettingsScreen.text;

// Side panel next to the inventory: search for an item, see how it is made. Click an ingredient to see its recipe.
final class RecipeScreen extends Screen {
    private static final int PW = 196;
    private static final int COLS = 9;
    private static final int ROWS = 3;
    private static final int CELL = 20;
    private static final int MUTED = 0xFF9AA0A6;

    private record Hit(int x, int y, int w, int h, ItemStack stack) {}

    private final Screen parent;
    private final List<Item> all = new ArrayList<>();
    private final Map<Item, String> names = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    private List<Item> shown = new ArrayList<>();
    private Item selected;
    private int recipeIndex;
    private int page;
    private String query = "";
    private EditBox search;
    private int px, py, ph;
    private int mxs, mys;

    RecipeScreen(Screen parent, ItemStack hovered) {
        super(Component.literal("Tarifler"));
        this.parent = parent;
        Minecraft mc = Minecraft.getInstance();
        RecipeData.rebuild(mc);
        for (Item item : RecipeData.BY_RESULT.keySet()) {
            all.add(item);
            names.put(item, item.getDefaultInstance().getHoverName().getString());
        }
        all.sort(Comparator.comparing((Item i) -> names.get(i)));
        if (hovered != null && !hovered.isEmpty()) {
            if (RecipeData.BY_RESULT.containsKey(hovered.getItem())) selected = hovered.getItem();
            else query = hovered.getHoverName().getString();
        }
        refilter();
    }

    @Override
    protected void init() {
        ph = Math.min(height - 8, 236);
        py = (height - ph) / 2;
        px = Math.max(2, Math.min(width / 2 + 94, width - PW - 2));
        search = new EditBox(font, px + 8, py + 24, PW - 16, 16, Component.literal("Ara"));
        search.setMaxLength(40);
        search.setValue(query);
        search.setResponder(t -> {
            query = t;
            page = 0;
            refilter();
        });
        addRenderableWidget(search);
    }

    private int pageCount() {
        return Math.max(1, (shown.size() + COLS * ROWS - 1) / (COLS * ROWS));
    }

    private void refilter() {
        String q = Fuzzy.normalize(query);
        if (q.isEmpty()) {
            shown = new ArrayList<>(all);
            return;
        }
        List<Item> matches = new ArrayList<>();
        Map<Item, Integer> score = new HashMap<>();
        for (Item item : all) {
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
            int s = Fuzzy.score(q, names.get(item), id);
            if (s >= 0) {
                matches.add(item);
                score.put(item, s);
            }
        }
        matches.sort(Comparator.comparingInt((Item i) -> score.get(i)).thenComparing(i -> names.get(i)));
        shown = matches;
        page = Math.min(page, pageCount() - 1);
    }

    private List<RecipeDisplay> recipes() {
        return selected == null ? List.of() : RecipeData.BY_RESULT.getOrDefault(selected, List.of());
    }

    private boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (in(mx, my, px + PW - 20, py + 5, 14, 14)) {
            onClose();
            return true;
        }
        int gx = px + 8;
        int gy = py + 46;
        if (in(mx, my, gx, gy, COLS * CELL, ROWS * CELL)) {
            int index = page * COLS * ROWS + (int) ((my - gy) / CELL) * COLS + (int) ((mx - gx) / CELL);
            if (index < shown.size()) {
                selected = shown.get(index);
                recipeIndex = 0;
            }
            return true;
        }
        if (in(mx, my, px + 8, gy + 62, 14, 12)) {
            page = Math.max(0, page - 1);
            return true;
        }
        if (in(mx, my, px + 26, gy + 62, 14, 12)) {
            page = Math.min(pageCount() - 1, page + 1);
            return true;
        }
        int total = recipes().size();
        if (total > 1 && in(mx, my, px + PW - 72, py + 127, 14, 12)) {
            recipeIndex = (recipeIndex - 1 + total) % total;
            return true;
        }
        if (total > 1 && in(mx, my, px + PW - 26, py + 127, 14, 12)) {
            recipeIndex = (recipeIndex + 1) % total;
            return true;
        }
        for (Hit hit : hits) {
            if (in(mx, my, hit.x(), hit.y(), hit.w(), hit.h()) && RecipeData.BY_RESULT.containsKey(hit.stack().getItem())) {
                selected = hit.stack().getItem();
                recipeIndex = 0;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    // ------------------------------------------------------------ drawing

    private void smallButton(GuiGraphicsExtractor g, int x, int y, String label) {
        boolean hov = in(mxs, mys, x, y, 14, 12);
        rrect(g, x, y, 14, 12, 3, hov ? 0x30FFFFFF : 0x14FFFFFF);
        rrectLine(g, x, y, 14, 12, 3, alpha(accent(), hov ? 0xFF : 0x90));
        g.text(font, label, x + 7 - font.width(label) / 2, y + 2, text(), false);
    }

    private ItemStack pick(SlotDisplay slot) {
        List<ItemStack> list = RecipeData.stacks(minecraft, slot);
        if (list.isEmpty()) return ItemStack.EMPTY;
        return list.get((int) (System.currentTimeMillis() / 900 % list.size()));
    }

    private void cell(GuiGraphicsExtractor g, int x, int y, ItemStack stack, boolean big) {
        int size = big ? 22 : 18;
        rrect(g, x, y, size, size, 3, 0x18FFFFFF);
        if (stack.isEmpty()) return;
        int off = big ? 3 : 1;
        g.item(stack, x + off, y + off);
        g.itemDecorations(font, stack, x + off, y + off, null);
        hits.add(new Hit(x, y, size, size, stack));
    }

    private void arrow(GuiGraphicsExtractor g, int x, int y) {
        int c = accent();
        g.fill(x, y + 2, x + 14, y + 4, c);
        g.fill(x + 10, y, x + 11, y + 6, c);
        g.fill(x + 11, y + 1, x + 12, y + 5, c);
        g.fill(x + 12, y + 2, x + 13, y + 4, c);
    }

    private void drawRecipe(GuiGraphicsExtractor g, RecipeDisplay d, int bx, int by) {
        Minecraft mc = minecraft;
        String type;
        if (d instanceof ShapedCraftingRecipeDisplay s) {
            type = "Şekilli tarif";
            for (int i = 0; i < s.ingredients().size(); i++) {
                int col = i % s.width();
                int row = i / s.width();
                if (col < 3 && row < 3) cell(g, bx + col * 19, by + row * 19, pick(s.ingredients().get(i)), false);
            }
            for (int i = 0; i < 9; i++) {
                if (i % 3 >= s.width() || i / 3 >= s.height()) rrect(g, bx + i % 3 * 19, by + i / 3 * 19, 18, 18, 3, 0x0CFFFFFF);
            }
            arrow(g, bx + 66, by + 25);
            cell(g, bx + 88, by + 18, pick(d.result()), true);
        } else if (d instanceof ShapelessCraftingRecipeDisplay s) {
            type = "Şekilsiz tarif";
            for (int i = 0; i < 9; i++) {
                ItemStack stack = i < s.ingredients().size() ? pick(s.ingredients().get(i)) : ItemStack.EMPTY;
                cell(g, bx + i % 3 * 19, by + i / 3 * 19, stack, false);
            }
            arrow(g, bx + 66, by + 25);
            cell(g, bx + 88, by + 18, pick(d.result()), true);
        } else {
            List<SlotDisplay> inputs = new ArrayList<>();
            if (d instanceof FurnaceRecipeDisplay f) {
                type = "Fırın";
                inputs.add(f.ingredient());
                inputs.add(f.fuel());
            } else if (d instanceof StonecutterRecipeDisplay st) {
                type = "Taş kesici";
                inputs.add(st.input());
            } else if (d instanceof SmithingRecipeDisplay sm) {
                type = "Demirci masası";
                inputs.add(sm.template());
                inputs.add(sm.base());
                inputs.add(sm.addition());
            } else {
                type = "Tarif";
            }
            int x = bx;
            for (SlotDisplay in : inputs) {
                cell(g, x, by + 18, pick(in), false);
                x += 20;
            }
            arrow(g, x + 4, by + 25);
            cell(g, x + 26, by + 16, pick(d.result()), true);
        }
        g.text(font, L.t(type), px + 10, py + 139, MUTED, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        mxs = (int) g.mouseX();
        mys = (int) g.mouseY();
        hits.clear();
        if (parent != null) parent.extractRenderState(g);

        int a = accent();
        int b = second();
        int bg = alpha(Config.INSTANCE.guiColor, 0xE8);
        glow(g, px, py, PW, ph, 8, a);
        gradientRrect(g, px, py, PW, ph, 8, bg, lerp(bg, alpha(b, 0xE8), 0.16f));
        rrectLine(g, px, py, PW, ph, 8, alpha(a, 0x70));
        g.text(font, L.t("Tarifler"), px + 10, py + 9, a, true);

        boolean closeHover = in(mxs, mys, px + PW - 20, py + 5, 14, 14);
        rrect(g, px + PW - 20, py + 5, 14, 14, 4, closeHover ? 0xC0E04848 : 0x30FFFFFF);
        g.text(font, "×", px + PW - 13 - font.width("×") / 2, py + 8, 0xFFFFFFFF, false);

        // item list
        int gx = px + 8;
        int gy = py + 46;
        int start = page * COLS * ROWS;
        String hoverName = "";
        for (int i = 0; i < COLS * ROWS; i++) {
            int index = start + i;
            if (index >= shown.size()) break;
            Item item = shown.get(index);
            int x = gx + i % COLS * CELL;
            int y = gy + i / COLS * CELL;
            boolean hov = in(mxs, mys, x, y, CELL, CELL);
            boolean sel = item == selected;
            rrect(g, x + 1, y + 1, CELL - 2, CELL - 2, 3, sel ? alpha(a, 0x50) : hov ? 0x30FFFFFF : 0x12FFFFFF);
            if (sel) rrectLine(g, x + 1, y + 1, CELL - 2, CELL - 2, 3, a);
            g.item(item.getDefaultInstance(), x + 2, y + 2);
            if (hov) hoverName = names.get(item);
        }
        if (shown.isEmpty()) g.text(font, L.t("Sonuç yok"), gx + 4, gy + 6, MUTED, true);

        smallButton(g, px + 8, gy + 62, "‹");
        smallButton(g, px + 26, gy + 62, "›");
        g.text(font, (page + 1) + "/" + pageCount(), px + 46, gy + 64, MUTED, true);

        // recipe
        int ry = py + 124;
        g.fill(px + 8, ry, px + PW - 8, ry + 1, alpha(a, 0x60));
        List<RecipeDisplay> list = recipes();
        if (selected == null || list.isEmpty()) {
            g.text(font, L.t("Tarif yok"), px + 10, ry + 8, MUTED, true);
        } else {
            recipeIndex = Math.max(0, Math.min(recipeIndex, list.size() - 1));
            g.text(font, names.get(selected), px + 10, ry + 5, a, true);
            if (list.size() > 1) {
                smallButton(g, px + PW - 72, py + 127, "‹");
                String n = (recipeIndex + 1) + "/" + list.size();
                g.text(font, n, px + PW - 56 + (28 - font.width(n)) / 2, py + 129, text(), true);
                smallButton(g, px + PW - 26, py + 127, "›");
            }
            drawRecipe(g, list.get(recipeIndex), px + 20, py + 152);
        }

        for (Hit hit : hits) {
            if (in(mxs, mys, hit.x(), hit.y(), hit.w(), hit.h())) hoverName = hit.stack().getHoverName().getString();
        }
        if (!hoverName.isEmpty()) g.text(font, hoverName, px + 10, py + ph - 14, 0xFFFFFFFF, true);
        super.extractRenderState(g);
    }
}
