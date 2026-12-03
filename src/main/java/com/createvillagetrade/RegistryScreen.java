package com.createvillagetrade;

import com.createvillagetrade.data.ProsperityLevel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class RegistryScreen extends AbstractContainerScreen<RegistryMenu> {
    public RegistryScreen(RegistryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 320;
        this.imageHeight = 150;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        this.renderBackground(g, mouseX, mouseY, partial);
        super.render(g, mouseX, mouseY, partial);

        int prosper = menu.prosperity();
        ProsperityLevel level = menu.prosperityLevel();
        int threshold = menu.prosperityThreshold();
        Component progress = threshold > 0
                ? Component.literal(prosper + "/" + threshold)
                : Component.translatable("create_villagetrade.prosperity.max", prosper);

        int y = topPos + 8;
        g.drawString(font, Component.translatable("create_villagetrade.registry.title"), leftPos + 8, y, 0xFFFF80);

        // Этап 6.1: уровень деревни отдельной строкой под заголовком
        y += 14;
        g.drawString(font, Component.translatable("create_villagetrade.village.level", level.displayName(), progress),
                leftPos + 8, y, 0x80FF80);
        y += 14;

        int count = menu.lines();
        for (int i = 0; i < count; i++) {
            int base = 1 + i * RegistryMenu.FIELDS;
            int itemId = menu.value(base);
            int filled = menu.value(base + 1);
            int target = menu.value(base + 2);
            int price = menu.value(base + 3);
            int days = menu.value(base + 5);
            int grace = menu.value(base + 6);
            Item item = BuiltInRegistries.ITEM.byId(itemId);
            String name = new ItemStack(item).getHoverName().getString();
            int pct = target > 0 ? Math.round(filled * 100f / target) : 0;
            String line = name + "  " + filled + "/" + target + " (" + pct + "%)  " + String.format("%.3f", price / 1000.0) + " изум.";
            if (grace == 1) line += "  [уходит, ещё " + days + " дн.]";
            else line += "  [сменится через " + days + " дн.]";
            g.drawString(font, line, leftPos + 8, y, grace == 1 ? 0xFFAA55 : 0xE0E0E0);
            y += 12;
        }

        // Этап 6.1: итоговая строка процветания
        y += 4;
        g.drawString(font, Component.translatable(
                "create_villagetrade.prosperity.line", prosper, level.displayName(), progress),
                leftPos + 8, y, 0x80FF80);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xC0101010);
    }
}
