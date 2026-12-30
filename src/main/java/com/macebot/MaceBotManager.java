package com.macebot;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.MovementType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import java.util.UUID;

public class MaceBotManager {
    public enum BotMode {
        GROUND("Ground / Normal"),
        SHIELD_STUN("Shield Stun-Slam"),
        MID_AIR("Mid-Air Hover"),
        WIND_DUEL("Wind Charge Duel");

        public final String label;
        BotMode(String label) { this.label = label; }
        public BotMode next() {
            BotMode[] vals = values();
            return vals[(this.ordinal() + 1) % vals.length];
        }
    }

    public static boolean active = false;
    public static boolean fightBack = true;
    public static BotMode mode = BotMode.GROUND;
    public static int maxTotems = 3;
    public static int currentTotems = 3;
    public static int simulatedPingMs = 0;

    public static OtherClientPlayerEntity botEntity;
    public static Vec3d savedAnchorPos;
    public static float savedYaw, savedPitch;
    public static float botHealth = 20.0f;
    public static int botAttackCooldown = 0;
    public static int botWindChargeCooldown = 0;
    public static int shieldDisabledTicks = 0;
    public static Vec3d botVelocity = Vec3d.ZERO;

    public static void startSession() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null) return;
        if (active) stopSession();

        active = true;
        savedAnchorPos = player.getPos();
        savedYaw = player.getYaw();
        savedPitch = player.getPitch();
        currentTotems = maxTotems;
        botHealth = 20.0f;
        shieldDisabledTicks = 0;

        GameProfile profile = new GameProfile(UUID.randomUUID(), "MacePracticeBot");
        botEntity = new OtherClientPlayerEntity(world, profile);
        Vec3d forward = player.getRotationVector().multiply(5.0);
        double spawnY = (mode == BotMode.MID_AIR) ? player.getY() + 6.0 : player.getY();

        botEntity.refreshPositionAndAngles(
            player.getX() + forward.x, spawnY, player.getZ() + forward.z,
            player.getYaw() + 180f, 0f
        );
        equipKit(botEntity);
        world.addEntity(botEntity);
    }

    public static void stopSession() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (botEntity != null && client.world != null) {
            client.world.removeEntity(botEntity.getId(), Entity.RemovalReason.DISCARDED);
            botEntity = null;
        }
        if (active && client.player != null && savedAnchorPos != null) {
            client.player.setPosition(savedAnchorPos);
            client.player.setVelocity(Vec3d.ZERO);
            client.player.setYaw(savedYaw);
            client.player.setPitch(savedPitch);
        }
        active = false;
    }

    public static void equipKit(OtherClientPlayerEntity bot) {
        if (bot == null) return;
        bot.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        bot.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        bot.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        bot.equipStack(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        bot.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.MACE));
        ItemStack offhand = (mode == BotMode.SHIELD_STUN) ? new ItemStack(Items.SHIELD) : new ItemStack(Items.TOTEM_OF_UNDYING);
        bot.equipStack(EquipmentSlot.OFFHAND, offhand);
    }

    public static void onTick(MinecraftClient client) {
        if (!active || botEntity == null || client.player == null || client.world == null) return;
        ClientPlayerEntity player = client.player;

        if (shieldDisabledTicks > 0) shieldDisabledTicks--;
        if (botAttackCooldown > 0) botAttackCooldown--;
        if (botWindChargeCooldown > 0) botWindChargeCooldown--;

        if (mode == BotMode.SHIELD_STUN && shieldDisabledTicks == 0) {
            botEntity.setCurrentHand(Hand.OFF_HAND);
        } else {
            botEntity.clearActiveItem();
        }

        if (mode == BotMode.MID_AIR) {
            double targetY = savedAnchorPos.y + 6.5 + Math.sin(client.world.getTime() * 0.1) * 1.2;
            botVelocity = new Vec3d(botVelocity.x * 0.85, (targetY - botEntity.getY()) * 0.15, botVelocity.z * 0.85);
        } else if (!botEntity.isOnGround()) {
            botVelocity = botVelocity.add(0, -0.08, 0).multiply(0.98);
        } else if (botVelocity.y < 0) {
            botVelocity = new Vec3d(botVelocity.x * 0.6, 0, botVelocity.z * 0.6);
        }

        botEntity.move(MovementType.SELF, botVelocity);

        double dx = player.getX() - botEntity.getX();
        double dz = player.getZ() - botEntity.getZ();
        float targetYaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        botEntity.setYaw(targetYaw);
        botEntity.setHeadYaw(targetYaw);

        if (fightBack) MaceBotCombat.tickAI(client, player, dx, dz);
    }

    public static boolean handlePlayerAttack(Entity target) {
        return MaceBotCombat.handlePlayerAttack(target);
    }

    public static void triggerClientWindChargeBoost() {
        MaceBotCombat.triggerClientWindChargeBoost();
    }
}
