package com.macebot;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public class MaceBotWidgets {
    public static void drawActionCard(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, ItemStack icon, String label, boolean enabled, int mx, int my) {
        boolean hov = enabled && isInside(mx, my, x, y, w, h);
        ctx.fill(x, y, x + w, y + h, hov ? 0xFF4ADE80 : 0xFF32323B);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF212128);
        ctx.drawItem(icon, x + (w / 2) - 8, y + 7);
        int tw = tr.getWidth(label);
        ctx.drawTextWithShadow(tr, label, x + (w - tw) / 2, y + 29, enabled ? 0xFFFFFFFF : 0xFF666672);
    }

    public static void drawToggleRow(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, ItemStack icon, String label, boolean state, int mx, int my) {
        boolean hov = isInside(mx, my, x, y, w, h);
        ctx.fill(x, y, x + w, y + h, hov ? 0xFF4B4B57 : 0xFF2C2C35);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1E1E24);

        int textX = x + 5;
        if (!icon.isEmpty()) {
            ctx.drawItem(icon, x + 3, y + 1);
            textX = x + 22;
        }
        ctx.drawTextWithShadow(tr, label, textX, y + (h - 8) / 2, 0xFFCCCCCC);

        int swW = 22;
        int swH = 10;
        int swX = x + w - swW - 5;
        int swY = y + (h - swH) / 2;
        ctx.fill(swX, swY, swX + swW, swY + swH, state ? 0xFF22C55E : 0xFF3F3F46);
        int knobX = state ? (swX + swW - 9) : (swX + 1);
        ctx.fill(knobX, swY + 1, knobX + 8, swY + swH - 1, 0xFFFFFFFF);
    }

    public static void drawValueRow(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, ItemStack icon, String label, String val, int mx, int my) {
        boolean hov = isInside(mx, my, x, y, w, h);
        ctx.fill(x, y, x + w, y + h, hov ? 0xFF4B4B57 : 0xFF2C2C35);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1E1E24);

        int textX = x + 5;
        if (!icon.isEmpty()) {
            ctx.drawItem(icon, x + 3, y + 1);
            textX = x + 22;
            ctx.drawTextWithShadow(tr, label, textX, y + (h - 8) / 2, 0xFFAAAAAA);
        }
        int vw = tr.getWidth(val);
        int vx = icon.isEmpty() ? x + (w - vw) / 2 : x + w - vw - 5;
        ctx.drawTextWithShadow(tr, val, vx, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    public static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
