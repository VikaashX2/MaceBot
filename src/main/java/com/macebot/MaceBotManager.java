package com.macebot;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.MovementType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MaceBotManager {
    public enum BotMode {
        ELYTRA_STATIC("Elytra Hover (Static)", "Elytra Static"),
        GROUND("Ground / Normal", "Ground"),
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

        public BotInstance(int index, OtherClientPlayerEntity entity, Vec3d pos, int totems) {
            this.index = index; this.entity = entity; this.staticPos = pos; this.totems = totems;
        }
        public void updateNameTag() {
            entity.setCustomName(Text.literal("§fbot " + index + " §c" + Math.max(0, Math.round(health)) + " ❤"));
            entity.setCustomNameVisible(true);
        }
    }

    public static boolean active = false, fightBack = false, lookAtPlayer = true, shielding = true;
    public static boolean takeDamage = true, autoRekit = true, endlessTotems = true;
    public static int rekitThreshold = 2, armorTier = 0, botCount = 3, maxTotems = 3, currentTotems = 3, simulatedPingMs = 0;
    public static BotMode mode = BotMode.ELYTRA_STATIC;

    public static final ItemStack[] hotbarKit = new ItemStack[]{
        new ItemStack(Items.MACE), new ItemStack(Items.NETHERITE_AXE), new ItemStack(Items.SHIELD),
        new ItemStack(Items.WIND_CHARGE, 64), new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.ELYTRA),
        new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 16), new ItemStack(Items.ENDER_PEARL, 16), new ItemStack(Items.NETHERITE_SPEAR)
    };

    public static final List<BotInstance> bots = new ArrayList<>();
    public static Vec3d savedAnchorPos;
    public static float savedYaw, savedPitch;

    public static String armorLabel() { return armorTier == 1 ? "Diamond" : (armorTier == 2 ? "None" : "Netherite"); }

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
        ClientWorld w = client.world;
        if (p == null || w == null) return;
        if (active) stopSession();

        active = true;
        savedAnchorPos = new Vec3d(p.getX(), p.getY(), p.getZ());
        savedYaw = p.getYaw(); savedPitch = p.getPitch();

        Vec3d fwd = new Vec3d(p.getRotationVector().x, 0, p.getRotationVector().z).normalize();
        if (!(fwd.lengthSquared() >= 0.01)) fwd = new Vec3d(0, 0, 1);
        Vec3d right = new Vec3d(-fwd.z, 0, fwd.x);

        for (int i = 0; botCount > i; i++) {
            double side = (i - (botCount - 1) / 2.0) * 3.5;
            double dist = 5.5 + (i % 2) * 2.5;
            double h = (mode == BotMode.ELYTRA_STATIC || mode == BotMode.MID_AIR) ? (5.0 + (i % 3) * 2.5) : 0.0;
            Vec3d pos = new Vec3d(p.getX() + fwd.x * dist + right.x * side, p.getY() + h, p.getZ() + fwd.z * dist + right.z * side);

            OtherClientPlayerEntity e = new OtherClientPlayerEntity(w, new GameProfile(UUID.randomUUID(), "bot_" + (i + 1)));
            e.refreshPositionAndAngles(pos.x, pos.y, pos.z, p.getYaw() + 180f, 0f);
            BotInstance inst = new BotInstance(i + 1, e, pos, maxTotems);
            MaceBotKits.equipBotKit(inst);
            inst.updateNameTag();
            bots.add(inst);
            w.addEntity(e);
        }
    }

    public static void stopSession() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world != null) {
            for (BotInstance b : bots) client.world.removeEntity(b.entity.getId(), Entity.RemovalReason.DISCARDED);
        }
        bots.clear();
        if (active && client.player != null && savedAnchorPos != null) {
            client.player.setPosition(savedAnchorPos); client.player.setVelocity(Vec3d.ZERO);
            client.player.setYaw(savedYaw); client.player.setPitch(savedPitch);
        }
        active = false;
    }

    public static void refreshAllKits() { for (BotInstance b : bots) MaceBotKits.equipBotKit(b); }

    public static void onTick(MinecraftClient client) {
        if (!active || bots.isEmpty() || client.player == null || client.world == null) return;
        for (BotInstance b : bots) tickBot(client, client.player, b);
    }

    private static void tickBot(MinecraftClient client, ClientPlayerEntity p, BotInstance b) {
        if (b.shieldDisabledTicks > 0) b.shieldDisabledTicks--;
        if (b.attackCooldown > 0) b.attackCooldown--;
        if (b.windCooldown > 0) b.windCooldown--;

        if (shielding && b.shieldDisabledTicks == 0) b.entity.setCurrentHand(Hand.OFF_HAND);
        else b.entity.clearActiveItem();

        if (mode == BotMode.ELYTRA_STATIC) {
            b.velocity = Vec3d.ZERO; b.entity.setPosition(b.staticPos); b.entity.setVelocity(Vec3d.ZERO);
            b.entity.setPose(EntityPose.GLIDING);
        } else {
            b.entity.setPose(EntityPose.STANDING);
            if (mode == BotMode.MID_AIR) {
                double ty = b.staticPos.y + Math.sin(client.world.getTime() * 0.1 + b.index) * 1.2;
                b.velocity = new Vec3d(b.velocity.x * 0.85, (ty - b.entity.getY()) * 0.15, b.velocity.z * 0.85);
            } else if (!b.entity.isOnGround()) b.velocity = b.velocity.add(0, -0.08, 0).multiply(0.98);
            else if (0 > b.velocity.y) b.velocity = new Vec3d(b.velocity.x * 0.6, 0, b.velocity.z * 0.6);
            b.entity.move(MovementType.SELF, b.velocity);
        }

        double dx = p.getX() - b.entity.getX(), dy = p.getEyeY() - b.entity.getEyeY(), dz = p.getZ() - b.entity.getZ();
        if (lookAtPlayer) {
            float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
            float pitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI));
            b.entity.setYaw(yaw); b.entity.setHeadYaw(yaw); b.entity.setBodyYaw(yaw); b.entity.setPitch(pitch);
        }
        if (fightBack && mode != BotMode.ELYTRA_STATIC) MaceBotCombat.tickAI(client, p, b, dx, dz);
    }

    public static boolean handlePlayerAttack(Entity t) { return MaceBotCombat.handlePlayerAttack(t); }
    public static void triggerClientWindChargeBoost() { MaceBotCombat.triggerClientWindChargeBoost(); }
}
