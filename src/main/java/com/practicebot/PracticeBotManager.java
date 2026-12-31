package com.practicebot;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;

import java.util.UUID;

public class PracticeBotManager {
    private static final PracticeBotManager INSTANCE = new PracticeBotManager();
    public static final int BOT_ENTITY_ID = -777777;

    public enum ArenaBiome {
        MUSHROOM("Mushroom", Blocks.MYCELIUM, Blocks.DIRT),
        PLAINS("Plains", Blocks.GRASS_BLOCK, Blocks.DIRT),
        DESERT("Desert", Blocks.SAND, Blocks.SANDSTONE),
        BADLANDS("Badlands", Blocks.RED_SAND, Blocks.TERRACOTTA),
        SNOW("Snow", Blocks.SNOW_BLOCK, Blocks.PACKED_ICE),
        FLAT("Flat", Blocks.SMOOTH_STONE, Blocks.STONE);

        public final String name;
        public final Block topBlock;
        public final Block subBlock;

        ArenaBiome(String name, Block topBlock, Block subBlock) {
            this.name = name;
            this.topBlock = topBlock;
            this.subBlock = subBlock;
        }
    }

    public enum CrystalArmor {
        FULL_PROT("Full Prot 4"),
        SINGLE_BLAST("Single Blast"),
        DOUBLE_BLAST("Double Blast");

        public final String label;
        CrystalArmor(String label) { this.label = label; }
        public CrystalArmor next() {
            return values()[(this.ordinal() + 1) % values().length];
        }
    }

    public enum TotemPreset {
        EIGHT("8", 8),
        FOURTEEN("14", 14),
        TWENTY("20", 20),
        ENDLESS("Endless", -1);

        public final String label;
        public final int count;
        TotemPreset(String label, int count) {
            this.label = label;
            this.count = count;
        }
        public TotemPreset next() {
            return values()[(this.ordinal() + 1) % values().length];
        }
    }

    public boolean autoRekit = true;
    public int rekitTotemThreshold = 3;
    public boolean takeDamage = true;
    public ArenaBiome selectedBiome = ArenaBiome.PLAINS;

    public CrystalArmor crystalArmor = CrystalArmor.SINGLE_BLAST;
    public TotemPreset totemPreset = TotemPreset.ENDLESS;
    public int pingMs = 0;
    public boolean fightBack = false;
    public boolean thorns = false;

    private OtherClientPlayerEntity botEntity;
    private Vec3d botVelocity = Vec3d.ZERO;
    private int remainingTotems = -1;
    private int hurtCooldown = 0;
    private int attackCooldown = 0;
    private boolean initializedWorld = false;

    public static PracticeBotManager getInstance() {
        return INSTANCE;
    }

    public boolean isInPracticeWorld(MinecraftClient client) {
        return client.world != null && client.player != null;
    }

    public void createAndJoinArenaWorld(MinecraftClient client) {
        if (client.world != null) return;
        String worldName = "PracticeBot_Arena_" + System.currentTimeMillis();
        LevelInfo levelInfo = new LevelInfo(
                worldName,
                GameMode.SURVIVAL,
                false,
                Difficulty.NORMAL,
                true,
                new GameRules(client.getEnabledFeatures()),
                client.getResourcePackManager().getEnabledFeatures()
        );
        GeneratorOptions genOptions = new GeneratorOptions(12345L, false, false);
        client.createIntegratedServerLoader().createAndStart(
                worldName,
                levelInfo,
                genOptions,
                WorldPresets::createFlatOptions,
                client.currentScreen
        );
    }

    public void leaveWorld(MinecraftClient client) {
        despawnBot(client);
        initializedWorld = false;
        if (client.world != null) {
            client.world.disconnect();
            client.disconnect();
        }
    }
    public void applyCurrentKitAndSettings(MinecraftClient client) {
        if (client.getServer() != null && client.player != null) {
            MinecraftServer server = client.getServer();
            server.execute(() -> {
                ServerPlayerEntity sp = server.getPlayerManager().getPlayer(client.player.getUuid());
                if (sp != null) {
                    PracticeBotKits.equipPlayer(server, sp);
                }
            });
        }
        resetBotGear(client);
    }

    public void applyArenaBiomeBlocks(MinecraftClient client) {
        if (client.getServer() == null || client.player == null) return;
        MinecraftServer server = client.getServer();
        BlockPos center = client.player.getBlockPos();
        ArenaBiome biome = selectedBiome;

        server.execute(() -> {
            ServerWorld world = server.getOverworld();
            int floorY = center.getY() - 1;
            for (int dx = -24; dx <= 24; dx++) {
                for (int dz = -24; dz <= 24; dz++) {
                    BlockPos top = new BlockPos(center.getX() + dx, floorY, center.getZ() + dz);
                    BlockPos sub = top.down();
                    world.setBlockState(top, biome.topBlock.getDefaultState());
                    world.setBlockState(sub, biome.subBlock.getDefaultState());
                }
            }
        });
    }

    public void spawnOrResetBot(MinecraftClient client) {
        if (client.world == null || client.player == null) return;
        despawnBot(client);

        GameProfile profile = new GameProfile(UUID.randomUUID(), "PracticeBot");
        botEntity = new OtherClientPlayerEntity(client.world, profile);
        botEntity.setId(BOT_ENTITY_ID);

        Vec3d look = client.player.getRotationVec(1.0f);
        Vec3d spawnPos = client.player.getPos().add(look.x * 3.5, 0, look.z * 3.5);
        botEntity.refreshPositionAndAngles(spawnPos.x, client.player.getY(), spawnPos.z, client.player.getYaw() + 180f, 0f);
        botVelocity = Vec3d.ZERO;

        client.world.addEntity(botEntity);
        resetBotGear(client);
    }

    public void despawnBot(MinecraftClient client) {
        if (client.world != null && botEntity != null) {
            client.world.removeEntity(botEntity.getId(), Entity.RemovalReason.DISCARDED);
        }
        botEntity = null;
    }

    public void resetBotGear(MinecraftClient client) {
        if (botEntity == null || client.world == null) return;
        RegistryWrapper.WrapperLookup lookup = client.world.getRegistryManager();
        remainingTotems = totemPreset.count;

        botEntity.setHealth(20.0f);
        botEntity.equipStack(EquipmentSlot.MAINHAND, enchant(Items.NETHERITE_SWORD, lookup, Enchantments.SHARPNESS, 5));
        botEntity.equipStack(EquipmentSlot.OFFHAND, remainingTotems == 0 ? ItemStack.EMPTY : new ItemStack(Items.TOTEM_OF_UNDYING));

        int thornsLvl = thorns ? 3 : 0;
        botEntity.equipStack(EquipmentSlot.HEAD, makeArmor(Items.NETHERITE_HELMET, lookup, false, thornsLvl));
        botEntity.equipStack(EquipmentSlot.CHEST, makeArmor(Items.NETHERITE_CHESTPLATE, lookup, false, thornsLvl));

        boolean legBlast = (crystalArmor == CrystalArmor.SINGLE_BLAST || crystalArmor == CrystalArmor.DOUBLE_BLAST);
        boolean bootBlast = (crystalArmor == CrystalArmor.DOUBLE_BLAST);
        botEntity.equipStack(EquipmentSlot.LEGS, makeArmor(Items.NETHERITE_LEGGINGS, lookup, legBlast, thornsLvl));
        botEntity.equipStack(EquipmentSlot.FEET, makeArmor(Items.NETHERITE_BOOTS, lookup, bootBlast, thornsLvl));
    }

    private ItemStack makeArmor(Item item, RegistryWrapper.WrapperLookup lookup, boolean blastProt, int thornsLvl) {
        ItemStack stack = new ItemStack(item);
        RegistryWrapper.Impl<Enchantment> reg = lookup.getOrThrow(RegistryKeys.ENCHANTMENT);
        RegistryKey<Enchantment> protKey = blastProt ? Enchantments.BLAST_PROTECTION : Enchantments.PROTECTION;
        reg.getOptional(protKey).ifPresent(e -> stack.addEnchantment(e, 4));
        reg.getOptional(Enchantments.UNBREAKING).ifPresent(e -> stack.addEnchantment(e, 3));
        if (thornsLvl > 0) {
            reg.getOptional(Enchantments.THORNS).ifPresent(e -> stack.addEnchantment(e, thornsLvl));
        }
        return stack;
    }

    private ItemStack enchant(Item item, RegistryWrapper.WrapperLookup lookup, RegistryKey<Enchantment> key, int lvl) {
        ItemStack stack = new ItemStack(item);
        RegistryWrapper.Impl<Enchantment> reg = lookup.getOrThrow(RegistryKeys.ENCHANTMENT);
        reg.getOptional(key).ifPresent(e -> stack.addEnchantment(e, lvl));
        return stack;
    }

    public void onPlayerAttackBot(MinecraftClient client, Entity target) {
        if (target == null || target.getId() != BOT_ENTITY_ID || botEntity == null || client.player == null) return;
        if (hurtCooldown > 0) return;

        hurtCooldown = 10;
        botEntity.hurtTime = 10;
        botEntity.maxHurtTime = 10;
        client.world.playSound(client.player, botEntity.getBlockPos(), SoundEvents.ENTITY_PLAYER_HURT, botEntity.getSoundCategory(), 1.0f, 1.0f);

        float damage = 6.0f;
        float newHealth = botEntity.getHealth() - damage;
        if (newHealth <= 0.0f) {
            if (remainingTotems == -1 || remainingTotems > 0) {
                if (remainingTotems > 0) remainingTotems--;
                botEntity.setHealth(1.0f);
                botEntity.setAbsorptionAmount(8.0f);
                client.particleManager.addEmitter(botEntity, ParticleTypes.TOTEM_OF_UNDYING, 30);
                client.world.playSound(client.player, botEntity.getBlockPos(), SoundEvents.ITEM_TOTEM_USE, botEntity.getSoundCategory(), 1.0f, 1.0f);
                if (remainingTotems == 0) {
                    botEntity.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                }
            } else {
                resetBotGear(client);
            }
        } else {
            botEntity.setHealth(newHealth);
        }

        Vec3d diff = botEntity.getPos().subtract(client.player.getPos()).normalize();
        botVelocity = new Vec3d(diff.x * 0.42, 0.36, diff.z * 0.42);
    }

    public void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            botEntity = null;
            initializedWorld = false;
            return;
        }

        if (!initializedWorld && client.getServer() != null) {
            initializedWorld = true;
            applyCurrentKitAndSettings(client);
            applyArenaBiomeBlocks(client);
            spawnOrResetBot(client);
        }

        if (client.getServer() != null) {
            MinecraftServer server = client.getServer();
            boolean invulnerable = !takeDamage;
            server.execute(() -> {
                ServerPlayerEntity sp = server.getPlayerManager().getPlayer(client.player.getUuid());
                if (sp != null && sp.getAbilities().invulnerable != invulnerable && !sp.isCreative()) {
                    sp.getAbilities().invulnerable = invulnerable;
                    sp.sendAbilitiesUpdate();
                }
            });
        }

        if (autoRekit && PracticeBotKits.getCurrentKit() == PracticeBotKits.KitType.CRYSTAL) {
            int totems = countPlayerTotems(client);
            if (totems <= rekitTotemThreshold) {
                applyCurrentKitAndSettings(client);
            }
        }

        if (botEntity == null) return;
        if (hurtCooldown > 0) hurtCooldown--;
        if (attackCooldown > 0) attackCooldown--;

        Vec3d toPlayer = client.player.getEyePos().subtract(botEntity.getEyePos());
        double horiz = Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(toPlayer.z, toPlayer.x)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(toPlayer.y, horiz)));
        botEntity.setYaw(yaw);
        botEntity.setHeadYaw(yaw);
        botEntity.setPitch(pitch);

        if (fightBack) {
            double dist = botEntity.distanceTo(client.player);
            if (dist > 2.6) {
                Vec3d dir = new Vec3d(toPlayer.x, 0, toPlayer.z).normalize();
                botVelocity = new Vec3d(dir.x * 0.24, botVelocity.y, dir.z * 0.24);
            } else if (attackCooldown == 0) {
                botEntity.swingHand(Hand.MAIN_HAND);
                attackCooldown = 12;
            }
        }

        double vy = botVelocity.y - 0.08;
        Vec3d nextPos = botEntity.getPos().add(botVelocity.x, vy, botVelocity.z);
        double groundY = client.player.getY();
        if (nextPos.y <= groundY) {
            nextPos = new Vec3d(nextPos.x, groundY, nextPos.z);
            vy = 0;
            botVelocity = new Vec3d(botVelocity.x * 0.65, 0, botVelocity.z * 0.65);
        } else {
            botVelocity = new Vec3d(botVelocity.x * 0.91, vy, botVelocity.z * 0.91);
        }

        botEntity.setPosition(nextPos);
        botEntity.setBoundingBox(new Box(
                nextPos.x - 0.3, nextPos.y, nextPos.z - 0.3,
                nextPos.x + 0.3, nextPos.y + 1.8, nextPos.z + 0.3
        ));
    }

    private int countPlayerTotems(MinecraftClient client) {
        int count = 0;
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            if (client.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                count += client.player.getInventory().getStack(i).getCount();
            }
        }
        return count;
    }
}
