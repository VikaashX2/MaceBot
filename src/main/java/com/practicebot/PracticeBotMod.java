package com.practicebot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class PracticeBotMod implements ClientModInitializer {
    public static final String MOD_ID = "practicebot";
    private static KeyBinding openGuiKey;
    private static boolean openScreenNextTick = false;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.practicebot.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.practicebot"
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("pbot")
                    .executes(context -> {
                        openScreenNextTick = true;
                        return 1;
                    }));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                openScreenNextTick = true;
            }
            if (openScreenNextTick && client.currentScreen == null) {
                openScreenNextTick = false;
                client.setScreen(new PracticeBotScreen());
            }
            PracticeBotManager.getInstance().tick(client);
        });
    }
}

