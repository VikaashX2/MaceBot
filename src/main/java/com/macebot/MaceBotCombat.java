package com.macebot;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class MaceBotCombat {
    public static void tickAI(MinecraftClient client, ClientPlayerEntity player, double dx, double dz) {
        double dist = MaceBotManager.botEntity.distanceTo(player);

        if ((MaceBotManager.mode == MaceBotManager.BotMode.WIND_DUEL || MaceBotManager.mode == MaceBotManager.BotMode.GROUND)
                && MaceBotManager.botEntity.isOnGround() && dist < 9.0 && MaceBotManager.botWindChargeCooldown == 0) {
            MaceBotManager.botVelocity = new Vec3d(dx * 0.09, 1.2, dz * 0.09);
            client.world.playSound(player, MaceBotManager.botEntity.getBlockPos(), SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
            client.particleManager.addParticle(ParticleTypes.GUST_EMITTER_SMALL, MaceBotManager.botEntity.getX(), MaceBotManager.botEntity.getY(), MaceBotManager.botEntity.getZ(), 0, 0, 0);
            MaceBotManager.botWindChargeCooldown = (MaceBotManager.mode == MaceBotManager.BotMode.WIND_DUEL) ? 45 : 70;
        }

        if (dist <= 3.5 && MaceBotManager.botAttackCooldown == 0 && MaceBotManager.shieldDisabledTicks == 0) {
            MaceBotManager.botEntity.swingHand(Hand.MAIN_HAND);
            boolean isSmash = MaceBotManager.botVelocity.y < -0.25 && !MaceBotManager.botEntity.isOnGround();

            player.animateDamage(0.0f);
            client.world.playSound(player, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.PLAYERS, 1.0f, 1.0f);
            player.takeKnockback(0.6, MaceBotManager.botEntity.getX() - player.getX(), MaceBotManager.botEntity.getZ() - player.getZ());

            if (isSmash) {
                client.world.playSound(player, player.getBlockPos(), SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, SoundCategory.PLAYERS, 1.0f, 1.0f);
                MaceBotManager.botVelocity = new Vec3d(MaceBotManager.botVelocity.x, 0.45, MaceBotManager.botVelocity.z);
            }
            MaceBotManager.botAttackCooldown = 16;
        }
    }

    public static boolean handlePlayerAttack(Entity target) {
        if (!MaceBotManager.active || target != MaceBotManager.botEntity) return false;

        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return true;

        ItemStack mainHand = player.getMainHandStack();
        boolean isAxe = mainHand.getItem() instanceof AxeItem;
        boolean isMace = mainHand.isOf(Items.MACE);

        if (MaceBotManager.mode == MaceBotManager.BotMode.SHIELD_STUN && MaceBotManager.shieldDisabledTicks == 0) {
            if (isAxe) {
                MaceBotManager.shieldDisabledTicks = 100;
                MaceBotManager.botEntity.clearActiveItem();
                client.world.playSound(player, MaceBotManager.botEntity.getBlockPos(), SoundEvents.ITEM_SHIELD_BREAK.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                player.sendMessage(Text.literal("§a[MaceBot] Shield Stunned! Swap to Mace and slam!"), true);
            } else {
                client.world.playSound(player, MaceBotManager.botEntity.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                Vec3d kb = new Vec3d(MaceBotManager.botEntity.getX() - player.getX(), 0, MaceBotManager.botEntity.getZ() - player.getZ()).normalize().multiply(0.3);
                MaceBotManager.botVelocity = new Vec3d(kb.x, 0.2, kb.z);
                player.sendMessage(Text.literal("§c[MaceBot] Blocked! Hit with an Axe first to stun."), true);
            }
            return true;
        }

        double damage = 6.0;
        double fallDist = player.fallDistance;

        if (isMace && fallDist > 1.5) {
            if (fallDist <= 3.0) damage += 4.0 * fallDist;
            else if (fallDist <= 8.0) damage += 12.0 + 2.0 * (fallDist - 3.0);
            else damage += 22.0 + (fallDist - 8.0);

            player.fallDistance = 0.0;
            player.setVelocity(player.getVelocity().x, 0.58, player.getVelocity().z);
            client.world.playSound(player, MaceBotManager.botEntity.getBlockPos(), SoundEvents.ITEM_MACE_SMASH_AIR, SoundCategory.PLAYERS, 1.0f, 1.0f);
            client.particleManager.addParticle(ParticleTypes.EXPLOSION, MaceBotManager.botEntity.getX(), MaceBotManager.botEntity.getY() + 1.0, MaceBotManager.botEntity.getZ(), 0, 0, 0);
        }

        MaceBotManager.botHealth -= (float) damage;
        MaceBotManager.botEntity.hurtTime = 10;
        Vec3d kb = new Vec3d(MaceBotManager.botEntity.getX() - player.getX(), 0, MaceBotManager.botEntity.getZ() - player.getZ()).normalize().multiply(0.5);
        MaceBotManager.botVelocity = new Vec3d(kb.x, 0.38, kb.z);

        if (MaceBotManager.botHealth <= 0) {
            if (MaceBotManager.currentTotems > 0) {
                MaceBotManager.currentTotems--;
                MaceBotManager.botHealth = 20.0f;
                client.world.playSound(player, MaceBotManager.botEntity.getBlockPos(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0f, 1.0f);
                client.particleManager.addParticle(ParticleTypes.TOTEM_OF_UNDYING, MaceBotManager.botEntity.getX(), MaceBotManager.botEntity.getY() + 1.0, MaceBotManager.botEntity.getZ(), 0, 0.5, 0);
                player.sendMessage(Text.literal("§6[MaceBot] Bot popped a Totem! (" + MaceBotManager.currentTotems + " left)"), true);
            } else {
                MaceBotManager.currentTotems = MaceBotManager.maxTotems;
                MaceBotManager.botHealth = 20.0f;
                player.sendMessage(Text.literal("§b[MaceBot] Bot died and auto-rekitted!"), true);
            }
        }
        return true;
    }

    public static void triggerClientWindChargeBoost() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (!MaceBotManager.active || player == null || client.world == null) return;

        if (player.getPitch() > 45.0f && player.isOnGround()) {
            Vec3d look = player.getRotationVector();
            player.setVelocity(-look.x * 0.6, 1.18, -look.z * 0.6);
            client.world.playSound(player, player.getBlockPos(), SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
            client.particleManager.addParticle(ParticleTypes.GUST_EMITTER_SMALL, player.getX(), player.getY(), player.getZ(), 0, 0, 0);
        }
    }
}

