package com.macebot;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public class MaceBotClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(MaceBotManager::onTick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("mbot")
                .executes(ctx -> {
                    MinecraftClient client = MinecraftClient.getInstance();
                    client.send(() -> client.setScreen(new MaceBotScreen()));
                    return 1;
                })
                .then(ClientCommandManager.literal("start")
                    .executes(ctx -> {
                        MaceBotManager.startSession();
                        ctx.getSource().sendFeedback(Text.literal("§a[MaceBot] Client-side practice started!"));
                        return 1;
                    }))
                .then(ClientCommandManager.literal("stop")
                    .executes(ctx -> {
                        MaceBotManager.stopSession();
                        ctx.getSource().sendFeedback(Text.literal("§c[MaceBot] Practice stopped."));
                        return 1;
                    }))
                .then(ClientCommandManager.literal("fightback")
                    .then(ClientCommandManager.argument("enabled", BoolArgumentType.bool())
                        .executes(ctx -> {
                            boolean val = BoolArgumentType.getBool(ctx, "enabled");
                            MaceBotManager.fightBack = val;
                            ctx.getSource().sendFeedback(Text.literal("§e[MaceBot] Fight back: " + val));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("totems")
                    .then(ClientCommandManager.argument("count", IntegerArgumentType.integer(0, 36))
                        .executes(ctx -> {
                            int count = IntegerArgumentType.getInteger(ctx, "count");
                            MaceBotManager.maxTotems = count;
                            MaceBotManager.currentTotems = count;
                            ctx.getSource().sendFeedback(Text.literal("§e[MaceBot] Totems: " + count));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("ping")
                    .then(ClientCommandManager.argument("ms", IntegerArgumentType.integer(0, 300))
                        .executes(ctx -> {
                            int ms = IntegerArgumentType.getInteger(ctx, "ms");
                            MaceBotManager.simulatedPingMs = ms;
                            ctx.getSource().sendFeedback(Text.literal("§e[MaceBot] Ping: " + ms + "ms"));
                            return 1;
                        })))
            );
        });
    }
}
