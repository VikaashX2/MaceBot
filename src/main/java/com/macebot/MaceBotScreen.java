package com.macebot;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MaceBotScreen extends Screen {
    public MaceBotScreen() {
        super(Text.literal("MaceBot Practice Settings"));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 5;
        int buttonWidth = 210;
        int buttonHeight = 20;
        int spacing = 24;

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(MaceBotManager.active ? "§cStop Practice Session" : "§aStart Practice Session"),
            button -> {
                if (MaceBotManager.active) {
                    MaceBotManager.stopSession();
                } else {
                    MaceBotManager.startSession();
                }
                this.close();
            }
        ).dimensions(centerX - buttonWidth / 2, startY, buttonWidth, buttonHeight).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Mode: §d" + MaceBotManager.mode.label),
            button -> {
                MaceBotManager.mode = MaceBotManager.mode.next();
                button.setMessage(Text.literal("Mode: §d" + MaceBotManager.mode.label));
            }
        ).dimensions(centerX - buttonWidth / 2, startY + spacing, buttonWidth, buttonHeight).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Fight Back: " + (MaceBotManager.fightBack ? "§aON" : "§cOFF")),
            button -> {
                MaceBotManager.fightBack = !MaceBotManager.fightBack;
                button.setMessage(Text.literal("Fight Back: " + (MaceBotManager.fightBack ? "§aON" : "§cOFF")));
            }
        ).dimensions(centerX - buttonWidth / 2, startY + spacing * 2, buttonWidth, buttonHeight).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Bot Totems: §e" + MaceBotManager.maxTotems),
            button -> {
                int[] presets = {0, 1, 3, 5, 10};
                int next = 3;
                for (int i = 0; i < presets.length; i++) {
                    if (presets[i] == MaceBotManager.maxTotems) {
                        next = presets[(i + 1) % presets.length];
                        break;
                    }
                }
                MaceBotManager.maxTotems = next;
                MaceBotManager.currentTotems = next;
                button.setMessage(Text.literal("Bot Totems: §e" + MaceBotManager.maxTotems));
            }
        ).dimensions(centerX - buttonWidth / 2, startY + spacing * 3, buttonWidth, buttonHeight).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Simulated Ping: §b" + MaceBotManager.simulatedPingMs + "ms"),
            button -> {
                MaceBotManager.simulatedPingMs = (MaceBotManager.simulatedPingMs + 50) % 200;
                button.setMessage(Text.literal("Simulated Ping: §b" + MaceBotManager.simulatedPingMs + "ms"));
            }
        ).dimensions(centerX - buttonWidth / 2, startY + spacing * 4, buttonWidth, buttonHeight).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Done"),
            button -> this.close()
        ).dimensions(centerX - buttonWidth / 2, startY + spacing * 5 + 8, buttonWidth, buttonHeight).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 5 - 20, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
