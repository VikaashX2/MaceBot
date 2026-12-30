package com.macebot.mixin;

import com.macebot.MaceBotManager;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public class ClientConnectionMixin {
    @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void onSendPacket(Packet<?> packet, CallbackInfo ci) {
        if (!MaceBotManager.active) return;

        if (packet instanceof PlayerMoveC2SPacket ||
            packet instanceof PlayerInteractEntityC2SPacket ||
            packet instanceof PlayerInteractItemC2SPacket ||
            packet instanceof HandSwingC2SPacket ||
            packet instanceof ClientCommandC2SPacket) {
            ci.cancel();
        }
    }
}
