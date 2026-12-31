package com.practicebot;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.Text;

import java.util.List;

public class PracticeBotScreen extends Screen {
    private boolean botSettingsOpen = false;
    private int selectedHotbarSlot = -1;

    private static final int PANEL_W = 340;
    private static final int PANEL_H = 228;

    public PracticeBotScreen() {
        super(Text.literal("Client Side Bot"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        PracticeBotManager mgr = PracticeBotManager.getInstance();
        int x = (this.width - PANEL_W) / 2;
        int y = (this.height - PANEL_H) / 2;

        context.fill(x, y, x + PANEL_W, y + PANEL_H, 0xE618181C);
        drawBorder(context, x, y, PANEL_W, PANEL_H, 0xFF3A3A42);

        context.drawTextWithShadow(this.textRenderer, "Client Side Bot", x + 10, y + 8, 0xFFFFFFFF);
        String pingHeader = "On the server " + mgr.pingMs + " ms";
        context.drawTextWithShadow(this.textRenderer, pingHeader, x + PANEL_W - this.textRenderer.getWidth(pingHeader) - 10, y + 8, 0xFFAAAAAA);

        int cardY = y + 22;
        int cardW = 102;
        int cardH = 44;
        boolean inWorld = mgr.isInPracticeWorld(this.client);

        drawTopCard(context, x + 10, cardY, cardW, cardH, new ItemStack(Items.HEART_OF_THE_SEA), "Go to world", !inWorld, false);
        drawTopCard(context, x + 119, cardY, cardW, cardH, new ItemStack(Items.BARRIER), "Leave world", inWorld, false);
        drawTopCard(context, x + 228, cardY, cardW, cardH, new ItemStack(Items.COMPARATOR), "Bot Settings", true, botSettingsOpen);

        int hbLabelY = y + 72;
        context.drawTextWithShadow(this.textRenderer, "Your hotbar", x + 10, hbLabelY, 0xFFCCCCCC);

        int hbY = hbLabelY + 12;
        RegistryWrapper.WrapperLookup lookup = (this.client != null && this.client.world != null) ? this.client.world.getRegistryManager() : null;
        List<ItemStack> hotbar = PracticeBotKits.getHotbarPreview(lookup);

        for (int i = 0; i < 9; i++) {
            int slotX = x + 10 + i * 18;
            int bg = (i == selectedHotbarSlot) ? 0xFF4A4A58 : 0xFF24242A;
            context.fill(slotX, hbY, slotX + 17, hbY + 17, bg);
            drawBorder(context, slotX, hbY, 17, 17, (i == selectedHotbarSlot) ? 0xFFFFFFFF : 0xFF3E3E48);
            ItemStack stack = hotbar.get(i);
            if (!stack.isEmpty()) {
                context.drawItem(stack, slotX + 1, hbY + 1);
                context.drawStackOverlay(this.textRenderer, stack, slotX + 1, hbY + 1);
            }
        }

        int kitBtnX = x + 176;
        int kitBtnW = 62;
        context.fill(kitBtnX, hbY, kitBtnX + kitBtnW, hbY + 17, 0xFF262630);
        drawBorder(context, kitBtnX, hbY, kitBtnW, 17, 0xFF555566);
        String kitText = "Kit: " + PracticeBotKits.getCurrentKit().displayName;
        context.drawCenteredTextWithShadow(this.textRenderer, kitText, kitBtnX + kitBtnW / 2, hbY + 5, 0xFFFFFFFF);

        int rekitX = x + 242;
        int rekitW = 88;
        drawToggleBox(context, rekitX, hbY - 6, rekitW, 15, "Auto rekit", mgr.autoRekit);

        context.fill(rekitX, hbY + 12, rekitX + rekitW, hbY + 27, 0xFF222228);
        drawBorder(context, rekitX, hbY + 12, rekitW, 15, 0xFF3A3A44);
        String threshText = "At " + mgr.rekitTotemThreshold + " totems";
        context.drawCenteredTextWithShadow(this.textRenderer, threshText, rekitX + rekitW / 2, hbY + 16, 0xFFDDDDDD);

        context.drawTextWithShadow(this.textRenderer, "Click two slots to swap items", x + 10, hbY + 21, 0xFF888894);

        int dmgY = y + 118;
        drawFullWidthToggle(context, x + 10, dmgY, PANEL_W - 20, 18, new ItemStack(Items.GOLDEN_APPLE), "Take damage", mgr.takeDamage);

        int bottomY = y + 142;
        if (botSettingsOpen) {
            renderBotSettingsPanel(context, x + 10, bottomY, PANEL_W - 20, mgr);
        } else {
            renderBiomeSelectorPanel(context, x + 10, bottomY, PANEL_W - 20, mouseX, mouseY, mgr);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderBiomeSelectorPanel(DrawContext context, int x, int y, int w, int mouseX, int mouseY, PracticeBotManager mgr) {
        PracticeBotManager.ArenaBiome[] biomes = PracticeBotManager.ArenaBiome.values();
        int colW = w / biomes.length;
        int boxH = 46;

        for (int i = 0; i < biomes.length; i++) {
            PracticeBotManager.ArenaBiome b = biomes[i];
            int bx = x + i * colW;
            boolean selected = (mgr.selectedBiome == b);

            context.fill(bx + 1, y + 6, bx + colW - 1, y + 6 + boxH, selected ? 0xFF2E2E38 : 0xFF202026);
            drawBorder(context, bx + 1, y + 6, colW - 2, boxH, selected ? 0xFFFFFFFF : 0xFF3A3A44);

            context.drawItem(new ItemStack(b.topBlock), bx + (colW - 16) / 2, y + 14);
            context.drawCenteredTextWithShadow(this.textRenderer, b.name, bx + colW / 2, y + 36, selected ? 0xFFFFFFFF : 0xFFBBBBBB);

            if (mouseX >= bx && mouseX <= bx + colW && mouseY >= y + 6 && mouseY <= y + 6 + boxH) {
                context.drawTooltip(this.textRenderer, Text.literal("The map you fight on"), mouseX, mouseY);
            }
        }
    }

    private void renderBotSettingsPanel(DrawContext context, int x, int y, int w, PracticeBotManager mgr) {
        int halfW = (w - 6) / 2;
        int rowH = 18;

        drawValueRow(context, x, y, halfW, rowH, new ItemStack(Items.NETHERITE_LEGGINGS), "Armor", mgr.crystalArmor.label);
        drawValueRow(context, x + halfW + 6, y, halfW, rowH, new ItemStack(Items.TOTEM_OF_UNDYING), "Totems", mgr.totemPreset.label);

        drawValueRow(context, x, y + 22, halfW, rowH, new ItemStack(Items.EMERALD), "Ping", mgr.pingMs + " ms");
        drawSwitchRow(context, x + halfW + 6, y + 22, halfW, rowH, new ItemStack(Items.NETHERITE_SWORD), "Fight back", mgr.fightBack);

        drawFullWidthToggle(context, x, y + 44, w, rowH, new ItemStack(Items.NETHERITE_CHESTPLATE), "Thorns", mgr.thorns);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (this.client == null) return super.mouseClicked(click, doubled);
        double mouseX = click.x();
        double mouseY = click.y();

        PracticeBotManager mgr = PracticeBotManager.getInstance();
        int x = (this.width - PANEL_W) / 2;
        int y = (this.height - PANEL_H) / 2;

        int cardY = y + 22;
        if (inside(mouseX, mouseY, x + 10, cardY, 102, 44) && !mgr.isInPracticeWorld(this.client)) {
            mgr.createAndJoinArenaWorld(this.client);
            return true;
        }
        if (inside(mouseX, mouseY, x + 119, cardY, 102, 44) && mgr.isInPracticeWorld(this.client)) {
            mgr.leaveWorld(this.client);
            return true;
        }
        if (inside(mouseX, mouseY, x + 228, cardY, 102, 44)) {
            botSettingsOpen = !botSettingsOpen;
            return true;
        }

        int hbY = y + 84;
        for (int i = 0; i < 9; i++) {
            int slotX = x + 10 + i * 18;
            if (inside(mouseX, mouseY, slotX, hbY, 17, 17)) {
                if (selectedHotbarSlot == -1) {
                    selectedHotbarSlot = i;
                } else {
                    PracticeBotKits.swapSlots(selectedHotbarSlot, i);
                    selectedHotbarSlot = -1;
                    mgr.applyCurrentKitAndSettings(this.client);
                }
                return true;
            }
        }

        if (inside(mouseX, mouseY, x + 176, hbY, 62, 17)) {
            RegistryWrapper.WrapperLookup lookup = (this.client.world != null) ? this.client.world.getRegistryManager() : null;
            PracticeBotKits.setKit(PracticeBotKits.getCurrentKit().next(), lookup);
            selectedHotbarSlot = -1;
            mgr.applyCurrentKitAndSettings(this.client);
            return true;
        }

        int rekitX = x + 242;
        if (inside(mouseX, mouseY, rekitX, hbY - 6, 88, 15)) {
            mgr.autoRekit = !mgr.autoRekit;
            return true;
        }
        if (inside(mouseX, mouseY, rekitX, hbY + 12, 88, 15)) {
            mgr.rekitTotemThreshold = (mgr.rekitTotemThreshold >= 6) ? 1 : mgr.rekitTotemThreshold + 1;
            return true;
        }

        if (inside(mouseX, mouseY, x + 10, y + 118, PANEL_W - 20, 18)) {
            mgr.takeDamage = !mgr.takeDamage;
            return true;
        }

        int bottomX = x + 10;
        int bottomY = y + 142;
        int bottomW = PANEL_W - 20;

        if (botSettingsOpen) {
            int halfW = (bottomW - 6) / 2;
            if (inside(mouseX, mouseY, bottomX, bottomY, halfW, 18)) {
                mgr.crystalArmor = mgr.crystalArmor.next();
                mgr.resetBotGear(this.client);
                return true;
            }
            if (inside(mouseX, mouseY, bottomX + halfW + 6, bottomY, halfW, 18)) {
                mgr.totemPreset = mgr.totemPreset.next();
                mgr.resetBotGear(this.client);
                return true;
            }
            if (inside(mouseX, mouseY, bottomX, bottomY + 22, halfW, 18)) {
                mgr.pingMs = (mgr.pingMs >= 160) ? 0 : mgr.pingMs + 40;
                return true;
            }
            if (inside(mouseX, mouseY, bottomX + halfW + 6, bottomY + 22, halfW, 18)) {
                mgr.fightBack = !mgr.fightBack;
                return true;
            }
            if (inside(mouseX, mouseY, bottomX, bottomY + 44, bottomW, 18)) {
                mgr.thorns = !mgr.thorns;
                mgr.resetBotGear(this.client);
                return true;
            }
        } else {
            PracticeBotManager.ArenaBiome[] biomes = PracticeBotManager.ArenaBiome.values();
            int colW = bottomW / biomes.length;
            for (int i = 0; i < biomes.length; i++) {
                if (inside(mouseX, mouseY, bottomX + i * colW, bottomY + 6, colW, 46)) {
                    mgr.selectedBiome = biomes[i];
                    mgr.applyArenaBiomeBlocks(this.client);
                    return true;
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    private void drawTopCard(DrawContext context, int x, int y, int w, int h, ItemStack icon, String label, boolean enabled, boolean active) {
        context.fill(x, y, x + w, y + h, active ? 0xFF2E2E3A : 0xFF202026);
        drawBorder(context, x, y, w, h, active ? 0xFFFFFFFF : 0xFF3A3A44);
        context.drawItem(icon, x + (w - 16) / 2, y + 8);
        context.drawCenteredTextWithShadow(this.textRenderer, label, x + w / 2, y + 30, enabled ? 0xFFFFFFFF : 0xFF666670);
    }

    private void drawToggleBox(DrawContext context, int x, int y, int w, int h, String label, boolean state) {
        context.fill(x, y, x + w, y + h, 0xFF222228);
        drawBorder(context, x, y, w, h, 0xFF3A3A44);
        context.drawTextWithShadow(this.textRenderer, label, x + 5, y + 4, 0xFFDDDDDD);
        drawPillSwitch(context, x + w - 22, y + 3, state);
    }

    private void drawFullWidthToggle(DrawContext context, int x, int y, int w, int h, ItemStack icon, String label, boolean state) {
        context.fill(x, y, x + w, y + h, 0xFF202026);
        drawBorder(context, x, y, w, h, 0xFF383842);
        context.drawItem(icon, x + 4, y + 1);
        context.drawTextWithShadow(this.textRenderer, label, x + 24, y + 5, 0xFFE0E0E0);
        drawPillSwitch(context, x + w - 24, y + 5, state);
    }

    private void drawValueRow(DrawContext context, int x, int y, int w, int h, ItemStack icon, String label, String value) {
        context.fill(x, y, x + w, y + h, 0xFF202026);
        drawBorder(context, x, y, w, h, 0xFF383842);
        context.drawItem(icon, x + 3, y + 1);
        context.drawTextWithShadow(this.textRenderer, label, x + 22, y + 5, 0xFFBBBBBB);
        context.drawTextWithShadow(this.textRenderer, value, x + w - this.textRenderer.getWidth(value) - 6, y + 5, 0xFFFFFFFF);
    }

    private void drawSwitchRow(DrawContext context, int x, int y, int w, int h, ItemStack icon, String label, boolean state) {
        context.fill(x, y, x + w, y + h, 0xFF202026);
        drawBorder(context, x, y, w, h, 0xFF383842);
        context.drawItem(icon, x + 3, y + 1);
        context.drawTextWithShadow(this.textRenderer, label, x + 22, y + 5, 0xFFBBBBBB);
        drawPillSwitch(context, x + w - 22, y + 5, state);
    }

    private void drawPillSwitch(DrawContext context, int x, int y, boolean on) {
        context.fill(x, y, x + 18, y + 8, on ? 0xFF38B864 : 0xFF454550);
        int knobX = on ? x + 10 : x + 1;
        context.fill(knobX, y + 1, knobX + 7, y + 7, 0xFFFFFFFF);
    }

    private void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}

