package com.macebot;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public class MaceBotScreen extends Screen {
    private int panelX, panelY;
    private final int panelW = 310;
    private final int panelH = 216;
    private int selectedSlot = -1;

    public MaceBotScreen() {
        super(Text.literal("Client Side Bot"));
    }

    @Override
    protected void init() {
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = panelX, y = panelY;
        ctx.fill(x - 1, y - 1, x + panelW + 1, y + panelH + 1, 0xFF3A3A42);
        ctx.fill(x, y, x + panelW, y + panelH, 0xFF18181D);

        ctx.drawTextWithShadow(this.textRenderer, "Client Side Bot", x + 8, y + 6, 0xFFFFFFFF);
        String pingText = "On the server §f" + MaceBotManager.simulatedPingMs + " ms";
        ctx.drawTextWithShadow(this.textRenderer, pingText, x + panelW - this.textRenderer.getWidth(pingText) - 8, y + 6, 0xFF888894);
        ctx.fill(x, y + 18, x + panelW, y + 19, 0xFF2E2E36);

        int cardY = y + 24;
        MaceBotWidgets.drawActionCard(ctx, this.textRenderer, x + 8, cardY, 94, 44, new ItemStack(Items.HEART_OF_THE_SEA), "Go to world", !MaceBotManager.active, mouseX, mouseY);
        MaceBotWidgets.drawActionCard(ctx, this.textRenderer, x + 108, cardY, 94, 44, new ItemStack(Items.BARRIER), "Leave world", MaceBotManager.active, mouseX, mouseY);
        MaceBotWidgets.drawActionCard(ctx, this.textRenderer, x + 208, cardY, 94, 44, new ItemStack(Items.COMPARATOR), "Bot Settings", true, mouseX, mouseY);

        int hbLabelY = y + 74;
        ctx.drawTextWithShadow(this.textRenderer, "Your hotbar", x + 8, hbLabelY, 0xFFCCCCCC);
        int slotStartY = hbLabelY + 11;
        for (int i = 0; i < 9; i++) {
            int sx = x + 8 + i * 21;
            boolean hov = MaceBotWidgets.isInside(mouseX, mouseY, sx, slotStartY, 19, 19);
            ctx.fill(sx, slotStartY, sx + 19, slotStartY + 19, (selectedSlot == i) ? 0xFF4ADE80 : (hov ? 0xFF6B7280 : 0xFF32323B));
            ctx.fill(sx + 1, slotStartY + 1, sx + 18, slotStartY + 18, 0xFF121216);
            ItemStack stack = MaceBotManager.hotbarKit[i];
            if (!stack.isEmpty()) {
                ctx.drawItem(stack, sx + 1, slotStartY + 1);
                ctx.drawStackOverlay(this.textRenderer, stack, sx + 1, slotStartY + 1);
            }
        }
        ctx.drawTextWithShadow(this.textRenderer, "Click two slots to swap items", x + 8, slotStartY + 22, 0xFF777784);

        int rkX = x + 204;
        MaceBotWidgets.drawToggleRow(ctx, this.textRenderer, rkX, slotStartY - 2, 98, 15, ItemStack.EMPTY, "Auto rekit", MaceBotManager.autoRekit, mouseX, mouseY);
        MaceBotWidgets.drawValueRow(ctx, this.textRenderer, rkX, slotStartY + 16, 98, 15, ItemStack.EMPTY, "Threshold", "At " + MaceBotManager.rekitThreshold + " totems", mouseX, mouseY);

        int gridY = y + 121, rowH = 19, gapY = 3, col1X = x + 8, col2X = x + 157, colW = 145;
        MaceBotWidgets.drawToggleRow(ctx, this.textRenderer, col1X, gridY, colW, rowH, new ItemStack(Items.GOLDEN_APPLE), "Take damage", MaceBotManager.takeDamage, mouseX, mouseY);
        MaceBotWidgets.drawValueRow(ctx, this.textRenderer, col2X, gridY, colW, rowH, new ItemStack(Items.ELYTRA), "Mode", MaceBotManager.mode.shortLabel, mouseX, mouseY);

        MaceBotWidgets.drawValueRow(ctx, this.textRenderer, col1X, gridY + 22, colW, rowH, new ItemStack(Items.NETHERITE_CHESTPLATE), "Armor", MaceBotManager.armorLabel(), mouseX, mouseY);
        String totText = MaceBotManager.endlessTotems ? "Endless" : String.valueOf(MaceBotManager.maxTotems);
        MaceBotWidgets.drawValueRow(ctx, this.textRenderer, col2X, gridY + 22, colW, rowH, new ItemStack(Items.TOTEM_OF_UNDYING), "Totems", totText, mouseX, mouseY);

        MaceBotWidgets.drawValueRow(ctx, this.textRenderer, col1X, gridY + 44, colW, rowH, new ItemStack(Items.LIME_DYE), "Ping", MaceBotManager.simulatedPingMs + " ms", mouseX, mouseY);
        MaceBotWidgets.drawToggleRow(ctx, this.textRenderer, col2X, gridY + 44, colW, rowH, new ItemStack(Items.MACE), "Fight back", MaceBotManager.fightBack, mouseX, mouseY);

        MaceBotWidgets.drawToggleRow(ctx, this.textRenderer, col1X, gridY + 66, colW, rowH, new ItemStack(Items.SHIELD), "Shielding", MaceBotManager.shielding, mouseX, mouseY);
        String lookCount = (MaceBotManager.lookAtPlayer ? "Look:ON" : "Look:OFF") + " | " + MaceBotManager.botCount + "x";
        MaceBotWidgets.drawValueRow(ctx, this.textRenderer, col2X, gridY + 66, colW, rowH, new ItemStack(Items.ENDER_EYE), "Bots", lookCount, mouseX, mouseY);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = panelX, y = panelY, cardY = y + 24;

        if (MaceBotWidgets.isInside(mx, my, x + 8, cardY, 94, 44) && !MaceBotManager.active) {
            playClick(); MaceBotManager.startSession(); this.close(); return true;
        }
        if (MaceBotWidgets.isInside(mx, my, x + 108, cardY, 94, 44) && MaceBotManager.active) {
            playClick(); MaceBotManager.stopSession(); this.close(); return true;
        }
        if (MaceBotWidgets.isInside(mx, my, x + 208, cardY, 94, 44)) {
            playClick(); MaceBotManager.mode = MaceBotManager.mode.next(); MaceBotManager.refreshAllKits(); return true;
        }

        int slotStartY = y + 85;
        for (int i = 0; i < 9; i++) {
            if (MaceBotWidgets.isInside(mx, my, x + 8 + i * 21, slotStartY, 19, 19)) {
                playClick();
                if (selectedSlot == -1) selectedSlot = i;
                else {
                    ItemStack temp = MaceBotManager.hotbarKit[selectedSlot];
                    MaceBotManager.hotbarKit[selectedSlot] = MaceBotManager.hotbarKit[i];
                    MaceBotManager.hotbarKit[i] = temp;
                    selectedSlot = -1;
                }
                return true;
            }
        }

        int rkX = x + 204;
        if (MaceBotWidgets.isInside(mx, my, rkX, slotStartY - 2, 98, 15)) { playClick(); MaceBotManager.autoRekit = !MaceBotManager.autoRekit; return true; }
        if (MaceBotWidgets.isInside(mx, my, rkX, slotStartY + 16, 98, 15)) { playClick(); MaceBotManager.rekitThreshold = (MaceBotManager.rekitThreshold % 5) + 1; return true; }

        int gridY = y + 121, col1X = x + 8, col2X = x + 157, colW = 145, rowH = 19;
        if (MaceBotWidgets.isInside(mx, my, col1X, gridY, colW, rowH)) { playClick(); MaceBotManager.takeDamage = !MaceBotManager.takeDamage; return true; }
        if (MaceBotWidgets.isInside(mx, my, col2X, gridY, colW, rowH)) { playClick(); MaceBotManager.mode = MaceBotManager.mode.next(); MaceBotManager.refreshAllKits(); return true; }
        if (MaceBotWidgets.isInside(mx, my, col1X, gridY + 22, colW, rowH)) { playClick(); MaceBotManager.armorTier = (MaceBotManager.armorTier + 1) % 3; MaceBotManager.refreshAllKits(); return true; }
        if (MaceBotWidgets.isInside(mx, my, col2X, gridY + 22, colW, rowH)) { playClick(); MaceBotManager.cycleTotems(); return true; }
        if (MaceBotWidgets.isInside(mx, my, col1X, gridY + 44, colW, rowH)) { playClick(); MaceBotManager.simulatedPingMs = (MaceBotManager.simulatedPingMs + 50) % 200; return true; }
        if (MaceBotWidgets.isInside(mx, my, col2X, gridY + 44, colW, rowH)) { playClick(); MaceBotManager.fightBack = !MaceBotManager.fightBack; return true; }
        if (MaceBotWidgets.isInside(mx, my, col1X, gridY + 66, colW, rowH)) { playClick(); MaceBotManager.shielding = !MaceBotManager.shielding; MaceBotManager.refreshAllKits(); return true; }
        if (MaceBotWidgets.isInside(mx, my, col2X, gridY + 66, colW, rowH)) {
            playClick();
            MaceBotManager.botCount = (MaceBotManager.botCount % 5) + 1;
            if (MaceBotManager.botCount == 1) MaceBotManager.lookAtPlayer = !MaceBotManager.lookAtPlayer;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private void playClick() {
        if (this.client != null && this.client.player != null) this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.0f);
    }

    @Override
    public boolean shouldPause() { return false; }
}
