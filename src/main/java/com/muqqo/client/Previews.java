package com.muqqo.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class Previews {
    record Shulker(List<ItemStack> items) implements TooltipComponent {}
    record Map(MapId id, MapItemSavedData data) implements TooltipComponent {}

    public static Optional<TooltipComponent> find(ItemStack stack) {
        Config c = Config.INSTANCE;
        Minecraft mc = Minecraft.getInstance();

        if (c.shulkerPreview && !FabricLoader.getInstance().isModLoaded("shulkerboxtooltip")
                && stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock) {
            ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
            if (contents != null) {
                List<ItemStack> items = new ArrayList<>();
                for (ItemStackTemplate template : contents.nonEmptyItems()) items.add(template.create());
                if (!items.isEmpty()) return Optional.of(new Shulker(items));
            }
        }

        if (c.mapPreview && !FabricLoader.getInstance().isModLoaded("map-tooltip") && mc.level != null) {
            MapId id = stack.get(DataComponents.MAP_ID);
            if (id != null) {
                MapItemSavedData data = MapItem.getSavedData(id, mc.level);
                if (data != null) return Optional.of(new Map(id, data));
            }
        }
        return Optional.empty();
    }

    static ClientTooltipComponent client(TooltipComponent component) {
        if (component instanceof Shulker s) return new ShulkerView(s.items());
        if (component instanceof Map m) return new MapView(m);
        return null;
    }

    private record ShulkerView(List<ItemStack> items) implements ClientTooltipComponent {
        @Override
        public int getWidth(Font font) {
            return 9 * 18 + 4;
        }

        @Override
        public int getHeight(Font font) {
            return (items.size() + 8) / 9 * 18 + 6;
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
            g.fill(x, y, x + getWidth(font), y + getHeight(font) - 2, Config.INSTANCE.previewColor);
            for (int i = 0; i < items.size(); i++) {
                int ix = x + 3 + i % 9 * 18;
                int iy = y + 3 + i / 9 * 18;
                g.item(items.get(i), ix, iy);
                g.itemDecorations(font, items.get(i), ix, iy);
            }
        }
    }

    private record MapView(Map map) implements ClientTooltipComponent {
        private static int size() {
            return Math.max(32, Math.min(256, Config.INSTANCE.mapSize));
        }

        @Override
        public int getWidth(Font font) {
            return size();
        }

        @Override
        public int getHeight(Font font) {
            return size() + 4;
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
            MapRenderState state = new MapRenderState();
            Minecraft.getInstance().getMapRenderer().extractRenderState(map.id(), map.data(), state);
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(size() / 128f, size() / 128f);
            g.map(state);
            g.pose().popMatrix();
        }
    }
}
