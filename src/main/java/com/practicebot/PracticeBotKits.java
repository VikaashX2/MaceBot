package com.practicebot;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PracticeBotKits {

    public enum KitType {
        CRYSTAL("Crystal"),
        MACE("Mace"),
        NETHPOT("NethPot"),
        DIAPOT("DiaPot"),
        UHC("UHC"),
        AXE("Axe"),
        SWORD("Sword");

        public final String displayName;
        KitType(String displayName) { this.displayName = displayName; }
        public KitType next() {
            KitType[] vals = values();
            return vals[(this.ordinal() + 1) % vals.length];
        }
    }

    private static KitType currentKit = KitType.CRYSTAL;
    private static final List<ItemStack> customHotbar = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
    private static boolean initialized = false;

    public static KitType getCurrentKit() { return currentKit; }

    public static void setKit(KitType kit, RegistryWrapper.WrapperLookup lookup) {
        currentKit = kit;
        buildDefaultHotbar(kit, lookup);
        initialized = true;
    }

    public static List<ItemStack> getHotbarPreview(RegistryWrapper.WrapperLookup lookup) {
        if (!initialized && lookup != null) {
            buildDefaultHotbar(currentKit, lookup);
            initialized = true;
        }
        return customHotbar;
    }

    public static void swapSlots(int slotA, int slotB) {
        if (slotA < 0 || slotA >= 9 || slotB < 0 || slotB >= 9 || slotA == slotB) return;
        Collections.swap(customHotbar, slotA, slotB);
    }

    private static ItemStack enchant(Item item, int count, RegistryWrapper.WrapperLookup lookup, Object... enchantsAndLevels) {
        ItemStack stack = new ItemStack(item, count);
        if (lookup == null) return stack;
        RegistryWrapper.Impl<Enchantment> reg = lookup.getOrThrow(RegistryKeys.ENCHANTMENT);
        for (int i = 0; i < enchantsAndLevels.length; i += 2) {
            @SuppressWarnings("unchecked")
            RegistryKey<Enchantment> key = (RegistryKey<Enchantment>) enchantsAndLevels[i];
            int lvl = (int) enchantsAndLevels[i + 1];
            reg.getOptional(key).ifPresent(entry -> stack.addEnchantment(entry, lvl));
        }
        return stack;
    }

    private static ItemStack splashPotion(RegistryEntry<Potion> potion) {
        ItemStack stack = new ItemStack(Items.SPLASH_POTION, 1);
        stack.set(DataComponentTypes.POTION_CONTENTS, new PotionContentsComponent(potion));
        return stack;
    }

    public static void buildDefaultHotbar(KitType kit, RegistryWrapper.WrapperLookup lookup) {
        for (int i = 0; i < 9; i++) customHotbar.set(i, ItemStack.EMPTY);
        switch (kit) {
            case CRYSTAL -> {
                customHotbar.set(0, new ItemStack(Items.END_CRYSTAL, 64));
                customHotbar.set(1, new ItemStack(Items.OBSIDIAN, 64));
                customHotbar.set(2, enchant(Items.NETHERITE_SWORD, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(3, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 64));
                customHotbar.set(4, new ItemStack(Items.RESPAWN_ANCHOR, 64));
                customHotbar.set(5, new ItemStack(Items.GLOWSTONE, 64));
                customHotbar.set(6, new ItemStack(Items.ENDER_PEARL, 16));
                customHotbar.set(7, enchant(Items.NETHERITE_PICKAXE, 1, lookup, Enchantments.EFFICIENCY, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(8, new ItemStack(Items.TOTEM_OF_UNDYING, 1));
            }
            case MACE -> {
                customHotbar.set(0, enchant(Items.NETHERITE_SWORD, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(1, enchant(Items.SHIELD, 1, lookup, Enchantments.UNBREAKING, 3));
                customHotbar.set(2, new ItemStack(Items.GOLDEN_APPLE, 64));
                customHotbar.set(3, new ItemStack(Items.WIND_CHARGE, 64));
                customHotbar.set(4, enchant(Items.ELYTRA, 1, lookup, Enchantments.UNBREAKING, 3));
                customHotbar.set(5, enchant(Items.NETHERITE_SPEAR, 1, lookup, Enchantments.LUNGE, 3, Enchantments.UNBREAKING, 3));
                customHotbar.set(6, new ItemStack(Items.ENDER_PEARL, 16));
                customHotbar.set(7, enchant(Items.MACE, 1, lookup, Enchantments.DENSITY, 5, Enchantments.BREACH, 4, Enchantments.WIND_BURST, 1, Enchantments.UNBREAKING, 3));
                customHotbar.set(8, enchant(Items.NETHERITE_AXE, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.EFFICIENCY, 5));
            }
            case NETHPOT -> {
                customHotbar.set(0, enchant(Items.NETHERITE_SWORD, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(1, new ItemStack(Items.GOLDEN_APPLE, 64));
                customHotbar.set(2, new ItemStack(Items.ENDER_PEARL, 16));
                customHotbar.set(3, splashPotion(Potions.STRONG_HEALING));
                customHotbar.set(4, splashPotion(Potions.STRONG_HEALING));
                customHotbar.set(5, splashPotion(Potions.STRONG_HEALING));
                customHotbar.set(6, splashPotion(Potions.STRONG_SWIFTNESS));
                customHotbar.set(7, splashPotion(Potions.STRONG_STRENGTH));
                customHotbar.set(8, new ItemStack(Items.TOTEM_OF_UNDYING, 1));
            }
            case DIAPOT -> {
                customHotbar.set(0, enchant(Items.DIAMOND_SWORD, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(1, new ItemStack(Items.GOLDEN_APPLE, 64));
                customHotbar.set(2, new ItemStack(Items.ENDER_PEARL, 16));
                customHotbar.set(3, splashPotion(Potions.STRONG_HEALING));
                customHotbar.set(4, splashPotion(Potions.STRONG_HEALING));
                customHotbar.set(5, splashPotion(Potions.STRONG_HEALING));
                customHotbar.set(6, splashPotion(Potions.STRONG_HEALING));
                customHotbar.set(7, splashPotion(Potions.STRONG_SWIFTNESS));
                customHotbar.set(8, splashPotion(Potions.STRONG_STRENGTH));
            }
            case UHC -> {
                customHotbar.set(0, enchant(Items.DIAMOND_SWORD, 1, lookup, Enchantments.SHARPNESS, 4, Enchantments.UNBREAKING, 3));
                customHotbar.set(1, enchant(Items.DIAMOND_AXE, 1, lookup, Enchantments.SHARPNESS, 4, Enchantments.UNBREAKING, 3));
                customHotbar.set(2, enchant(Items.SHIELD, 1, lookup, Enchantments.UNBREAKING, 3));
                customHotbar.set(3, enchant(Items.BOW, 1, lookup, Enchantments.POWER, 4, Enchantments.UNBREAKING, 3));
                customHotbar.set(4, new ItemStack(Items.GOLDEN_APPLE, 16));
                customHotbar.set(5, new ItemStack(Items.WATER_BUCKET, 1));
                customHotbar.set(6, new ItemStack(Items.LAVA_BUCKET, 1));
                customHotbar.set(7, new ItemStack(Items.COBWEB, 64));
                customHotbar.set(8, new ItemStack(Items.OAK_PLANKS, 64));
            }
            case AXE -> {
                customHotbar.set(0, enchant(Items.DIAMOND_SWORD, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(1, enchant(Items.DIAMOND_AXE, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(2, enchant(Items.SHIELD, 1, lookup, Enchantments.UNBREAKING, 3));
                customHotbar.set(3, enchant(Items.CROSSBOW, 1, lookup, Enchantments.QUICK_CHARGE, 3, Enchantments.UNBREAKING, 3));
                customHotbar.set(4, new ItemStack(Items.GOLDEN_APPLE, 64));
                customHotbar.set(5, new ItemStack(Items.ARROW, 64));
            }
            case SWORD -> {
                customHotbar.set(0, enchant(Items.DIAMOND_SWORD, 1, lookup, Enchantments.SHARPNESS, 5, Enchantments.UNBREAKING, 3));
                customHotbar.set(1, new ItemStack(Items.GOLDEN_APPLE, 64));
            }
        }
    }

    public static void equipPlayer(MinecraftServer server, ServerPlayerEntity player) {
        if (server == null || player == null) return;
        RegistryWrapper.WrapperLookup lookup = server.getRegistryManager();
        if (!initialized) {
            buildDefaultHotbar(currentKit, lookup);
            initialized = true;
        }
        player.getInventory().clear();
        for (int i = 0; i < 9; i++) {
            player.getInventory().setStack(i, customHotbar.get(i).copy());
        }
        boolean diamond = (currentKit == KitType.DIAPOT || currentKit == KitType.UHC || currentKit == KitType.AXE || currentKit == KitType.SWORD);
        Item helm = diamond ? Items.DIAMOND_HELMET : Items.NETHERITE_HELMET;
        Item chest = diamond ? Items.DIAMOND_CHESTPLATE : Items.NETHERITE_CHESTPLATE;
        Item legs = diamond ? Items.DIAMOND_LEGGINGS : Items.NETHERITE_LEGGINGS;
        Item boots = diamond ? Items.DIAMOND_BOOTS : Items.NETHERITE_BOOTS;

        player.equipStack(EquipmentSlot.HEAD, enchant(helm, 1, lookup, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3));
        player.equipStack(EquipmentSlot.CHEST, enchant(chest, 1, lookup, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3));

        if (currentKit == KitType.CRYSTAL) {
            player.equipStack(EquipmentSlot.LEGS, enchant(legs, 1, lookup, Enchantments.BLAST_PROTECTION, 4, Enchantments.UNBREAKING, 3));
            for (int slot = 9; slot < 27; slot++) {
                player.getInventory().setStack(slot, new ItemStack(Items.TOTEM_OF_UNDYING, 1));
            }
        } else {
            player.equipStack(EquipmentSlot.LEGS, enchant(legs, 1, lookup, Enchantments.PROTECTION, 4, Enchantments.UNBREAKING, 3));
        }
        player.equipStack(EquipmentSlot.FEET, enchant(boots, 1, lookup, Enchantments.PROTECTION, 4, Enchantments.FEATHER_FALLING, 4, Enchantments.UNBREAKING, 3));

        if (currentKit == KitType.CRYSTAL || currentKit == KitType.MACE || currentKit == KitType.NETHPOT) {
            player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING, 1));
        } else if (currentKit == KitType.UHC || currentKit == KitType.AXE) {
            player.equipStack(EquipmentSlot.OFFHAND, enchant(Items.SHIELD, 1, lookup, Enchantments.UNBREAKING, 3));
        }
        player.setHealth(player.getMaxHealth());
        player.getHungerManager().setFoodLevel(20);
        player.clearStatusEffects();
        player.currentScreenHandler.sendContentUpdates();
    }
}

