package com.macebot;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.MovementType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MaceBotManager {
    public enum BotMode {
        ELYTRA_STATIC("Elytra Hover (Static)", "Elytra Static"),
        GROUND("Ground", "Ground"),
        MID_AIR("Mid-Air Hover", "Mid-Air"),
        WIND_DUEL("Wind Charge Duel", "Wind Duel");

        public final String label, shortLabel;
        BotMode(String l, String s) { this.label = l; this.shortLabel = s; }
        public BotMode next() { return values()[(this.ordinal() + 1) % values().length]; }
    }

    public static class BotInstance {
        public final int index;
        public final OtherClientPlayerEntity entity;
        public Vec3d staticPos, velocity = Vec3d.ZERO;
        public float health = 20.0f;
        public int totems, attackCooldown = 0, windCooldown = 0, shieldDisabledTicks = 0;

        public BotInstance(int index, OtherClientPlayerEntity entity, Vec3d staticPos) {
            this.index = index;
            this.entity = entity;
            this.staticPos = staticPos;
            this.totems = endlessTotems ? 999 : maxTotems;
        }

        public void updateNameTag() {
            entity.setCustomName(Text.literal("§fBot " + index + " §c" + (int) Math.ceil(health) + "❤"));
            entity.setCustomNameVisible(true);
        }
    }

    public static boolean active = false, fightBack = false, lookAtPlayer = true, shielding = false;
    public static boolean takeDamage = true, autoRekit = true, endlessTotems = true, thorns = false;
    public static int rekitThreshold = 2, armorTier = 2, botCount = 1, maxTotems = 0, currentTotems = 0, simulatedPingMs = 0;
    public static BotMode mode = BotMode.ELYTRA_STATIC;

    public static final ItemStack[] hotbarKit = new ItemStack[]{
        new ItemStack(Items.MACE),
        new ItemStack(Items.NETHERITE_AXE),
        new ItemStack(Items.WIND_CHARGE, 64),
        new ItemStack(Items.TOTEM_OF_UNDYING),
        new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 16),
        new ItemStack(Items.ENDER_PEARL, 16),
        new ItemStack(Items.NETHERITE_SWORD),
        new ItemStack(Items.SHIELD),
        new ItemStack(Items.TOTEM_OF_UNDYING)
    };

    public static final List<BotInstance> bots = new ArrayList<>();
    public static Vec3d savedAnchorPos;
    public static float savedYaw, savedPitch;

    public static String armorLabel() {
        return armorTier == 1 ? "Diamond" : (armorTier == 2 ? "Single Blast" : "None");
    }

    public static void cycleTotems() {
        if (endlessTotems) { endlessTotems = false; maxTotems = 0; }
        else if (maxTotems == 0) maxTotems = 3;
        else if (maxTotems == 3) maxTotems = 5;
        else if (maxTotems == 5) maxTotems = 10;
        else endlessTotems = true;
    }

    public static void startSession() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity p = client.player;
        ClientWorld world = client.world;
        if (p == null || world == null) return;
        if (active) stopSession();

        active = true;
        savedAnchorPos = new Vec3d(p.getX(), p.getY(), p.getZ());
        savedYaw = p.getYaw();
        savedPitch = p.getPitch();

        Vec3d fwd = new Vec3d(p.getRotationVector().x, 0, p.getRotationVector().z);
        if (0.01 > fwd.lengthSquared()) fwd = new Vec3d(0, 0, 1);
        else fwd = fwd.normalize();
        Vec3d right = new Vec3d(-fwd.z, 0, fwd.x);

        for (int i = 0; botCount > i; i++) {
            double sideOffset = (i - (botCount - 1) / 2.0) * 2.5;
            double heightOffset = (mode == BotMode.ELYTRA_STATIC || mode == BotMode.MID_AIR) ? 4.0 : 0.0;
            Vec3d spawnPos = savedAnchorPos.add(fwd.multiply(5.0)).add(right.multiply(sideOffset)).add(0, heightOffset, 0);

            OtherClientPlayerEntity botEntity = new OtherClientPlayerEntity(world, new GameProfile(UUID.randomUUID(), "MaceBot_" + (i + 1)));
            botEntity.setPosition(spawnPos.x, spawnPos.y, spawnPos.z);
            botEntity.setYaw(savedYaw + 180.0f);
            botEntity.setHeadYaw(savedYaw + 180.0f);
            world.addEntity(botEntity);

            BotInstance instance = new BotInstance(i + 1, botEntity, spawnPos);
            instance.updateNameTag();
            bots.add(instance);
        }
        refreshAllKits();
    }

    public static void stopSession() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world != null) {
            for (BotInstance b : bots) {
                client.world.removeEntity(b.entity.getId(), Entity.RemovalReason.DISCARDED);
            }
        }
        bots.clear();
        active = false;
    }

    public static void refreshAllKits() {
        MinecraftClient client = MinecraftClient.getInstance();
        ItemStack helmet = armorTier == 1 ? new ItemStack(Items.DIAMOND_HELMET) : (armorTier == 2 ? new ItemStack(Items.NETHERITE_HELMET) : ItemStack.EMPTY);
        ItemStack chest = armorTier == 1 ? new ItemStack(Items.DIAMOND_CHESTPLATE) : (armorTier == 2 ? new ItemStack(Items.NETHERITE_CHESTPLATE) : ItemStack.EMPTY);
        ItemStack legs = armorTier == 1 ? new ItemStack(Items.DIAMOND_LEGGINGS) : (armorTier == 2 ? new ItemStack(Items.NETHERITE_LEGGINGS) : ItemStack.EMPTY);
        ItemStack boots = armorTier == 1 ? new ItemStack(Items.DIAMOND_BOOTS) : (armorTier == 2 ? new ItemStack(Items.NETHERITE_BOOTS) : ItemStack.EMPTY);

        for (BotInstance b : bots) {
            b.entity.equipStack(EquipmentSlot.HEAD, helmet.copy());
            b.entity.equipStack(EquipmentSlot.CHEST, mode == BotMode.ELYTRA_STATIC ? new ItemStack(Items.ELYTRA) : chest.copy());
            b.entity.equipStack(EquipmentSlot.LEGS, legs.copy());
            b.entity.equipStack(EquipmentSlot.FEET, boots.copy());
            b.entity.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.MACE));
            b.entity.equipStack(EquipmentSlot.OFFHAND, shielding ? new ItemStack(Items.SHIELD) : new ItemStack(Items.TOTEM_OF_UNDYING));
        }

        if (client.getServer() != null && client.player != null) {
            ServerPlayerEntity sp = client.getServer().getPlayerManager().getPlayer(client.player.getUuid());
            if (sp != null) {
                sp.getInventory().clear();
                sp.equipStack(EquipmentSlot.HEAD, helmet.copy());
                sp.equipStack(EquipmentSlot.CHEST, chest.copy());
                sp.equipStack(EquipmentSlot.LEGS, legs.copy());
                sp.equipStack(EquipmentSlot.FEET, boots.copy());
                for (int i = 0; 9 > i && hotbarKit.length > i; i++) {
                    sp.getInventory().setStack(i, hotbarKit[i].copy());
                }
                sp.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                sp.currentScreenHandler.sendContentUpdates();
            }
        }
    }

    public static void onTick(MinecraftClient client) {
        if (!active) return;
        if (client.player == null || client.world == null) {
            stopSession();
            return;
        }
        for (BotInstance b : bots) {
            tickBot(b, client.player);
        }
    }

    private static void tickBot(BotInstance b, ClientPlayerEntity p) {
        if (b.attackCooldown > 0) b.attackCooldown--;
        if (b.windCooldown > 0) b.windCooldown--;
        if (b.shieldDisabledTicks > 0) b.shieldDisabledTicks--;

        if (lookAtPlayer) {
            double dx = p.getX() - b.entity.getX();
            double dy = (p.getY() + p.getStandingEyeHeight()) - (b.entity.getY() + b.entity.getStandingEyeHeight());
            double dz = p.getZ() - b.entity.getZ();
            double distXZ = Math.sqrt(dx * dx + dz * dz);
            float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
            float pitch = (float) -(MathHelper.atan2(dy, distXZ) * (180.0 / Math.PI));
            b.entity.setYaw(yaw);
            b.entity.setHeadYaw(yaw);
            b.entity.setPitch(pitch);
        }

        if (shielding && !(b.shieldDisabledTicks > 0)) {
            if (!b.entity.getOffHandStack().isOf(Items.SHIELD)) {
                b.entity.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            if (!b.entity.isUsingItem()) {
                b.entity.setCurrentHand(Hand.OFF_HAND);
            }
        } else if (b.entity.isUsingItem() && b.entity.getActiveHand() == Hand.OFF_HAND) {
            b.entity.clearActiveItem();
        }

        if (mode == BotMode.ELYTRA_STATIC || mode == BotMode.MID_AIR) {
            b.velocity = Vec3d.ZERO;
            b.entity.setPosition(b.staticPos.x, b.staticPos.y, b.staticPos.z);
            b.entity.setPose(mode == BotMode.ELYTRA_STATIC ? EntityPose.GLIDING : EntityPose.STANDING);
        } else {
            b.entity.setPose(EntityPose.STANDING);
            b.entity.move(MovementType.SELF, b.velocity);

            double drag = b.entity.isOnGround() ? 0.55 : 0.91;
            double gravity = b.entity.isOnGround() ? 0.0 : -0.08;
            double nextX = 0.003 > Math.abs(b.velocity.x * drag) ? 0.0 : b.velocity.x * drag;
            double nextY = (b.velocity.y + gravity) * 0.98;
            double nextZ = 0.003 > Math.abs(b.velocity.z * drag) ? 0.0 : b.velocity.z * drag;
            b.velocity = new Vec3d(nextX, nextY, nextZ);
        }
    }

    public static boolean handlePlayerAttack(Entity target) {
        if (!active || !takeDamage) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity p = client.player;
        if (p == null) return false;

        for (BotInstance b : bots) {
            if (b.entity == target) {
                if (p.getMainHandStack().isOf(Items.NETHERITE_AXE) && b.entity.isUsingItem()) {
                    b.shieldDisabledTicks = 100;
                    b.entity.clearActiveItem();
                    return true;
                }
                if (b.entity.isUsingItem() && b.entity.getActiveHand() == Hand.OFF_HAND) {
                    return true;
                }

                float damage = p.fallDistance > 1.5f && p.getMainHandStack().isOf(Items.MACE)
                    ? (float) Math.min(40.0, 6.0 + p.fallDistance * 3.5) : 7.0f;
                b.health -= damage;

                Vec3d kbDir = new Vec3d(b.entity.getX() - p.getX(), 0, b.entity.getZ() - p.getZ()).normalize();
                b.velocity = new Vec3d(kbDir.x * 0.55, 0.36, kbDir.z * 0.55);

                if (!(b.health > 0)) {
                    if (endlessTotems || b.totems > 0) {
                        if (!endlessTotems) b.totems--;
                        b.health = 10.0f;
                    } else {
                        b.health = 20.0f;
                        if (autoRekit) refreshAllKits();
                    }
                }
                b.updateNameTag();
                return true;
            }
        }
        return false;
    }

    public static void triggerClientWindChargeBoost() {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return;
        p.addVelocity(0, 1.15, 0);
    }
}

