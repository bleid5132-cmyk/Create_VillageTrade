package com.createvillagetrade;

import com.createvillagetrade.data.ProsperityLevel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Окно торгового реестра в стиле Create: латунный корпус с фаской и заклёпками,
 * тёмное внутреннее поле, латунная табличка с заголовком.
 */
public class RegistryScreen extends AbstractContainerScreen<RegistryMenu> {
    private static final int BRASS_TOP = 0xFFCBA45C;
    private static final int BRASS_BOTTOM = 0xFF8B6B2D;
    private static final int BRASS_HILITE = 0xFFEBD394;
    private static final int BRASS_SHADOW = 0xFF4C3813;
    private static final int BRASS_PLATE = 0xFF957237;
    private static final int PANEL_BG = 0xFF16110A;
    private static final int PANEL_EDGE = 0xFF3E2F14;
    private static final int SLOT_LINE = 0xFF2E2410;

    private static final int TEXT_TITLE = 0xFF2B1F07;
    private static final int TEXT_BODY = 0xFFE7DDC6;
    private static final int TEXT_ACCENT = 0xFFD9B679;
    private static final int TEXT_GOOD = 0xFF9BD97A;
    private static final int TEXT_WARN = 0xFFE8A24B;

    private static final int ROWS_Y = 44;
    private static final int ROW_H = 18;
    private static final int ICON_X = 10;
    private static final int TEXT_X = 30;
    private static final int PROSPERITY_Y = 120;

    public RegistryScreen(RegistryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 320;
        this.imageHeight = 150;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        // подсказка при наведении на иконку предмета
        int count = menu.lines();
        for (int i = 0; i < count; i++) {
            int ry = topPos + ROWS_Y + i * ROW_H;
            if (mouseX >= leftPos + ICON_X && mouseX < leftPos + ICON_X + 16
                    && mouseY >= ry && mouseY < ry + 16) {
                ItemStack stack = stackAt(i);
                if (!stack.isEmpty()) g.renderTooltip(font, stack, mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        int x1 = x + imageWidth, y1 = y + imageHeight;

        // тень под корпусом
        g.fill(x - 4, y - 4, x1 + 4, y1 + 4, 0x55000000);

        // латунный корпус: вертикальный градиент + статичная «шероховатость»
        for (int i = 0; i < imageHeight; i += 2) {
            float t = (float) i / (float) imageHeight;
            g.fill(x, y + i, x1, Math.min(y1, y + i + 2), lerp(BRASS_TOP, BRASS_BOTTOM, t));
        }
        for (int i = 0; i < 140; i++) {
            int px = x + (i * 53) % imageWidth;
            int py = y + (i * 37) % imageHeight;
            g.fill(px, py, px + 1, py + 1, 0x14FFFFFF);
        }

        // фаски: светлая сверху/слева, тёмная снизу/справа
        g.fill(x, y, x1, y + 2, BRASS_HILITE);
        g.fill(x, y, x + 2, y1, BRASS_HILITE);
        g.fill(x, y1 - 2, x1, y1, BRASS_SHADOW);
        g.fill(x1 - 2, y, x1, y1, BRASS_SHADOW);

        // заклёпки по углам
        rivet(g, x + 4, y + 4);
        rivet(g, x1 - 8, y + 4);
        rivet(g, x + 4, y1 - 8);
        rivet(g, x1 - 8, y1 - 8);

        // тёмное внутреннее поле
        g.fill(x + 7, y + 7, x1 - 7, y1 - 7, PANEL_EDGE);
        g.fill(x + 8, y + 8, x1 - 8, y1 - 8, PANEL_BG);

        // латунная табличка под заголовок
        g.fill(x + 8, y + 8, x1 - 8, y + 26, BRASS_PLATE);
        g.fill(x + 8, y + 8, x1 - 8, y + 9, BRASS_HILITE);
        g.fill(x + 8, y + 25, x1 - 8, y + 26, BRASS_SHADOW);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int w = imageWidth;
        g.drawString(font, this.title, 12, 13, TEXT_TITLE, false);

        ProsperityLevel level = menu.prosperityLevel();
        int prosper = menu.prosperity();
        int threshold = menu.prosperityThreshold();
        Component progress = threshold > 0
                ? Component.literal(prosper + "/" + threshold)
                : Component.translatable("create_villagetrade.prosperity.max", prosper);

        // разделитель под табличкой
        g.fill(10, 30, w - 10, 31, PANEL_EDGE);
        g.drawString(font, Component.translatable("create_villagetrade.village.level", level.displayName(), progress),
                12, 34, TEXT_ACCENT, false);

        int count = menu.lines();
        for (int i = 0; i < count; i++) {
            int base = 1 + i * RegistryMenu.FIELDS;
            int filled = menu.value(base + 1);
            int target = menu.value(base + 2);
            int price = menu.value(base + 3);
            int days = menu.value(base + 5);
            boolean grace = menu.value(base + 6) == 1;

            ItemStack stack = stackAt(i);
            String name = stack.isEmpty() ? "?" : stack.getHoverName().getString();

            int ry = ROWS_Y + i * ROW_H;
            g.renderItem(stack, ICON_X, ry);

            int pct = target > 0 ? Math.round(filled * 100f / target) : 0;
            String line = name + "  " + filled + "/" + target + " (" + pct + "%)  "
                    + String.format("%.3f", price / 1000.0) + " изум."
                    + (grace ? "  [уходит, " + days + " дн.]" : "  [" + days + " дн.]");
            g.drawString(font, line, TEXT_X, ry + 4, grace ? TEXT_WARN : TEXT_BODY, false);

            // полоска заполнения потребности
            int barX = TEXT_X;
            int barW = w - TEXT_X - 14;
            int barY = ry + 14;
            g.fill(barX, barY, barX + barW, barY + 2, SLOT_LINE);
            int fillW = target > 0 ? (int) ((long) barW * Math.min(filled, target) / target) : 0;
            if (fillW > 0) g.fill(barX, barY, barX + fillW, barY + 2, grace ? TEXT_WARN : BRASS_TOP);
        }

        // итоговая строка процветания
        g.drawString(font, Component.translatable("create_villagetrade.prosperity.line", prosper, level.displayName(), progress),
                12, PROSPERITY_Y, TEXT_GOOD, false);
    }

    private ItemStack stackAt(int index) {
        int itemId = menu.value(1 + index * RegistryMenu.FIELDS);
        Item item = BuiltInRegistries.ITEM.byId(itemId);
        return new ItemStack(item);
    }

    private void rivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 3, y + 3, BRASS_SHADOW);
        g.fill(x, y, x + 2, y + 2, BRASS_HILITE);
        g.fill(x + 1, y + 1, x + 2, y + 2, BRASS_TOP);
    }

    private static int lerp(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int gch = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (gch << 8) | bl;
    }
}
