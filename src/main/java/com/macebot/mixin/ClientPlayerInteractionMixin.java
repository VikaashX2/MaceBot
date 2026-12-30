package com.macebot.mixin;

import com.macebot.MaceBotManager;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.WindChargeEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void onAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (MaceBotManager.handlePlayerAttack(target)) {
            ci.cancel();
        }
    }

    @Inject(method = "interactItem", at = @At("HEAD"), cancellable = true)
    private void onInteractItem(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (!MaceBotManager.active) return;

        ItemStack stack = player.getStackInHand(hand);
        World world = player.getEntityWorld();

        if (stack.isOf(Items.WIND_CHARGE)) {
            if (player.getItemCooldownManager().isCoolingDown(stack)) {
                cir.setReturnValue(ActionResult.FAIL);
                return;
            }
            player.getItemCooldownManager().set(stack, 10);
            if (player.getPitch() > 45.0f) {
                MaceBotManager.triggerClientWindChargeBoost();
            } else if (world.isClient()) {
                WindChargeEntity wc = new WindChargeEntity(player, world, player.getX(), player.getEyeY() - 0.1, player.getZ());
                wc.setVelocity(player, player.getPitch(), player.getYaw(), 0.0f, 1.5f, 1.0f);
                world.spawnEntity(wc);
            }
            cir.setReturnValue(ActionResult.SUCCESS);
            return;
        }

        if (stack.isOf(Items.ENDER_PEARL)) {
            if (player.getItemCooldownManager().isCoolingDown(stack)) {
                cir.setReturnValue(ActionResult.FAIL);
                return;
            }
            player.getItemCooldownManager().set(stack, 20);
            if (world.isClient()) {
                EnderPearlEntity pearl = new EnderPearlEntity(world, player, stack.copy());
                pearl.setVelocity(player, player.getPitch(), player.getYaw(), 0.0f, 1.5f, 1.0f);
                world.spawnEntity(pearl);
            }
            cir.setReturnValue(ActionResult.SUCCESS);
        }
    }
}
