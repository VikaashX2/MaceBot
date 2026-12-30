package com.macebot;

import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class MaceBotKits {
    private static final RegistryKey<Enchantment> LUNGE =
        RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.ofVanilla("lunge"));

    private static void addEnch(ItemStack stack, RegistryWrapper.WrapperLookup lookup, RegistryKey<Enchantment> key, int level) {
        if (lookup == null) return;
        lookup.getOptional(RegistryKeys.ENCHANTMENT)
              .flatMap(reg -> reg.getOptional(key))
              .ifPresent(entry -> stack.addEnchantment(entry, level));
    }

    private static ItemStack enchArmor(ItemStack stack, RegistryWrapper.WrapperLookup lookup, boolean blast, boolean isBoots) {
        addEnch(stack, lookup, blast ? Enchantments.BLAST_PROTECTION : Enchantments.PROTECTION, 4);
        addEnch(stack, lookup, Enchantments.UNBREAKING, 3);
        if (isBoots) {
            addEnch(stack, lookup, Enchantments.FEATHER_FALLING, 4);
        }
        return stack;
    }

    private static void applyArmor(LivingEntity e, RegistryWrapper.WrapperLookup lookup, boolean elytra) {
        if (MaceBotManager.armorTier == 0) {
            e.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
            e.equipStack(EquipmentSlot.CHEST, elytra ? new ItemStack(Items.ELYTRA) : ItemStack.EMPTY);
            e.equipStack(EquipmentSlot.LEGS, ItemStack.EMPTY);
            e.equipStack(EquipmentSlot.FEET, ItemStack.EMPTY);
        } else if (MaceBotManager.armorTier == 1) {
            e.equipStack(EquipmentSlot.HEAD, enchArmor(new ItemStack(Items.DIAMOND_HELMET), lookup, false, false));
            e.equipStack(EquipmentSlot.CHEST, elytra ? new ItemStack(Items.ELYTRA) : enchArmor(new ItemStack(Items.DIAMOND_CHESTPLATE), lookup, false, false));
            e.equipStack(EquipmentSlot.LEGS, enchArmor(new ItemStack(Items.DIAMOND_LEGGINGS), lookup, false, false));
            e.equipStack(EquipmentSlot.FEET, enchArmor(new ItemStack(Items.DIAMOND_BOOTS), lookup, false, true));
        } else {
            e.equipStack(EquipmentSlot.HEAD, enchArmor(new ItemStack(Items.NETHERITE_HELMET), lookup, false, false));
            e.equipStack(EquipmentSlot.CHEST, elytra ? new ItemStack(Items.ELYTRA) : enchArmor(new ItemStack(Items.NETHERITE_CHESTPLATE), lookup, false, false));
            e.equipStack(EquipmentSlot.LEGS, enchArmor(new ItemStack(Items.NETHERITE_LEGGINGS), lookup, true, false));
            e.equipStack(EquipmentSlot.FEET, enchArmor(new ItemStack(Items.NETHERITE_BOOTS), lookup, false, true));
        }
    }

    public static void equipBotKit(MaceBotManager.BotInstance b) {
        if (b == null || b.entity == null) return;
        OtherClientPlayerEntity e = b.entity;
        RegistryWrapper.WrapperLookup lookup = e.getEntityWorld().getRegistryManager();
        boolean elytra = MaceBotManager.mode == MaceBotManager.BotMode.ELYTRA_STATIC;

        applyArmor(e, lookup, elytra);

        if (MaceBotManager.shielding) {
            ItemStack shield = new ItemStack(Items.SHIELD);
            addEnch(shield, lookup, Enchantments.UNBREAKING, 3);
            e.equipStack(EquipmentSlot.MAINHAND, shield);
        } else {
            ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
            addEnch(sword, lookup, Enchantments.SHARPNESS, 5);
            addEnch(sword, lookup, Enchantments.UNBREAKING, 3);
            e.equipStack(EquipmentSlot.MAINHAND, sword);
        }
        e.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
    }

    public static void equipPlayerKit(ServerPlayerEntity sp) {
        if (sp == null) return;
        RegistryWrapper.WrapperLookup lookup = sp.getEntityWorld().getRegistryManager();
        sp.getInventory().clear();
        applyArmor(sp, lookup, false);

        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        addEnch(sword, lookup, Enchantments.SHARPNESS, 5);
        addEnch(sword, lookup, Enchantments.UNBREAKING, 3);

        ItemStack shield = new ItemStack(Items.SHIELD);
        addEnch(shield, lookup, Enchantments.UNBREAKING, 3);

        ItemStack elytra = new ItemStack(Items.ELYTRA);
        addEnch(elytra, lookup, Enchantments.UNBREAKING, 3);

        ItemStack spear = new ItemStack(Items.NETHERITE_SPEAR);
        addEnch(spear, lookup, LUNGE, 3);
        addEnch(spear, lookup, Enchantments.UNBREAKING, 3);

        ItemStack mace = new ItemStack(Items.MACE);
        addEnch(mace, lookup, Enchantments.DENSITY, 5);
        addEnch(mace, lookup, Enchantments.BREACH, 4);
        addEnch(mace, lookup, Enchantments.WIND_BURST, 1);
        addEnch(mace, lookup, Enchantments.UNBREAKING, 3);

        ItemStack axe = new ItemStack(Items.NETHERITE_AXE);
        addEnch(axe, lookup, Enchantments.SHARPNESS, 5);
        addEnch(axe, lookup, Enchantments.EFFICIENCY, 5);

        sp.getInventory().setStack(0, sword);
        sp.getInventory().setStack(1, shield);
        sp.getInventory().setStack(2, new ItemStack(Items.GOLDEN_APPLE, 64));
        sp.getInventory().setStack(3, new ItemStack(Items.WIND_CHARGE, 64));
        sp.getInventory().setStack(4, elytra);
        sp.getInventory().setStack(5, spear);
        sp.getInventory().setStack(6, new ItemStack(Items.ENDER_PEARL, 16));
        sp.getInventory().setStack(7, mace);
        sp.getInventory().setStack(8, axe);
        sp.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        sp.currentScreenHandler.sendContentUpdates();
    }
}
