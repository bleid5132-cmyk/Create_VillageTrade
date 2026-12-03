package com.createvillagetrade;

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
        int y = topPos + 8;
        g.drawString(font, Component.literal("Торговый реестр"), leftPos + 8, y, 0xFFFF80);
        y += 16;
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
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xC0101010);
    }
}
