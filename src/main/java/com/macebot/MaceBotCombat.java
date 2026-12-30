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
    public static void tickAI(MinecraftClient client, ClientPlayerEntity player, MaceBotManager.BotInstance b, double dx, double dz) {
        double dist = b.entity.distanceTo(player);

        if ((MaceBotManager.mode == MaceBotManager.BotMode.WIND_DUEL || MaceBotManager.mode == MaceBotManager.BotMode.GROUND)
                && b.entity.isOnGround() && 9.0 > dist && b.windCooldown == 0) {
            b.velocity = new Vec3d(dx * 0.09, 1.2, dz * 0.09);
            client.world.playSound(player, b.entity.getBlockPos(), SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
            client.particleManager.addParticle(ParticleTypes.GUST_EMITTER_SMALL, b.entity.getX(), b.entity.getY(), b.entity.getZ(), 0, 0, 0);
            b.windCooldown = (MaceBotManager.mode == MaceBotManager.BotMode.WIND_DUEL) ? 45 : 70;
        }

        if (3.5 >= dist && b.attackCooldown == 0 && b.shieldDisabledTicks == 0) {
            b.entity.swingHand(Hand.MAIN_HAND);
            boolean isSmash = -0.25 > b.velocity.y && !b.entity.isOnGround();

            if (MaceBotManager.takeDamage) {
                player.animateDamage(0.0f);
                client.world.playSound(player, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                player.takeKnockback(0.6, b.entity.getX() - player.getX(), b.entity.getZ() - player.getZ());
            }

            if (isSmash) {
                client.world.playSound(player, player.getBlockPos(), SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, SoundCategory.PLAYERS, 1.0f, 1.0f);
                b.velocity = new Vec3d(b.velocity.x, 0.45, b.velocity.z);
            }
            b.attackCooldown = 16;
        }
    }

    public static boolean handlePlayerAttack(Entity target) {
        if (!MaceBotManager.active) return false;

        MaceBotManager.BotInstance hitBot = null;
        for (MaceBotManager.BotInstance b : MaceBotManager.bots) {
            if (b.entity == target) {
                hitBot = b;
                break;
            }
        }
        if (hitBot == null) return false;

        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return true;

        ItemStack mainHand = player.getMainHandStack();
        boolean isAxe = mainHand.getItem() instanceof AxeItem;
        boolean isMace = mainHand.isOf(Items.MACE);

        if (MaceBotManager.shielding && hitBot.shieldDisabledTicks == 0) {
            if (isAxe) {
                hitBot.shieldDisabledTicks = 100;
                hitBot.entity.clearActiveItem();
                client.world.playSound(player, hitBot.entity.getBlockPos(), SoundEvents.ITEM_SHIELD_BREAK.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                player.sendMessage(Text.literal("§a[MaceBot] bot " + hitBot.index + " Shield Stunned!"), true);
            } else {
                client.world.playSound(player, hitBot.entity.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                if (MaceBotManager.mode != MaceBotManager.BotMode.ELYTRA_STATIC) {
                    Vec3d kb = new Vec3d(hitBot.entity.getX() - player.getX(), 0, hitBot.entity.getZ() - player.getZ()).normalize().multiply(0.3);
                    hitBot.velocity = new Vec3d(kb.x, 0.2, kb.z);
                }
                player.sendMessage(Text.literal("§c[MaceBot] Blocked! Hit with an Axe first."), true);
            }
            return true;
        }

        double damage = 6.0;
        double fallDist = player.fallDistance;

        if (isMace && fallDist > 1.5) {
            if (3.0 >= fallDist) damage += 4.0 * fallDist;
            else if (8.0 >= fallDist) damage += 12.0 + 2.0 * (fallDist - 3.0);
            else damage += 22.0 + (fallDist - 8.0);

            player.fallDistance = 0.0;
            player.setVelocity(player.getVelocity().x, 0.58, player.getVelocity().z);
            client.world.playSound(player, hitBot.entity.getBlockPos(), SoundEvents.ITEM_MACE_SMASH_AIR, SoundCategory.PLAYERS, 1.0f, 1.0f);
            client.particleManager.addParticle(ParticleTypes.EXPLOSION, hitBot.entity.getX(), hitBot.entity.getY() + 1.0, hitBot.entity.getZ(), 0, 0, 0);
        }

        hitBot.health -= (float) damage;
        hitBot.entity.hurtTime = 10;

        if (MaceBotManager.mode != MaceBotManager.BotMode.ELYTRA_STATIC) {
            Vec3d kb = new Vec3d(hitBot.entity.getX() - player.getX(), 0, hitBot.entity.getZ() - player.getZ()).normalize().multiply(0.5);
            hitBot.velocity = new Vec3d(kb.x, 0.38, kb.z);
        }

        if (0 >= hitBot.health) {
            if (MaceBotManager.endlessTotems || hitBot.totems > 0) {
                if (!MaceBotManager.endlessTotems) hitBot.totems--;
                hitBot.health = 20.0f;
                client.world.playSound(player, hitBot.entity.getBlockPos(), SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0f, 1.0f);
                client.particleManager.addParticle(ParticleTypes.TOTEM_OF_UNDYING, hitBot.entity.getX(), hitBot.entity.getY() + 1.0, hitBot.entity.getZ(), 0, 0.5, 0);
                String left = MaceBotManager.endlessTotems ? "Endless" : (hitBot.totems + " left");
                player.sendMessage(Text.literal("§6[MaceBot] bot " + hitBot.index + " popped a Totem! (" + left + ")"), true);
            } else {
                hitBot.totems = MaceBotManager.maxTotems;
                hitBot.health = 20.0f;
                player.sendMessage(Text.literal("§b[MaceBot] bot " + hitBot.index + " auto-rekitted!"), true);
            }
        }
        hitBot.updateNameTag();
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
