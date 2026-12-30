package com.macebot;

import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class MaceBotKits {
    public static void equipBotKit(MaceBotManager.BotInstance b) {
        if (b == null || b.entity == null) return;
        OtherClientPlayerEntity e = b.entity;
        boolean elytra = MaceBotManager.mode == MaceBotManager.BotMode.ELYTRA_STATIC;

        if (MaceBotManager.armorTier == 2) {
            e.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
            e.equipStack(EquipmentSlot.CHEST, elytra ? new ItemStack(Items.ELYTRA) : ItemStack.EMPTY);
            e.equipStack(EquipmentSlot.LEGS, ItemStack.EMPTY);
            e.equipStack(EquipmentSlot.FEET, ItemStack.EMPTY);
        } else if (MaceBotManager.armorTier == 1) {
            e.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            e.equipStack(EquipmentSlot.CHEST, new ItemStack(elytra ? Items.ELYTRA : Items.DIAMOND_CHESTPLATE));
            e.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            e.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        } else {
            e.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
            e.equipStack(EquipmentSlot.CHEST, new ItemStack(elytra ? Items.ELYTRA : Items.NETHERITE_CHESTPLATE));
            e.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
            e.equipStack(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        }

        e.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SPEAR));
        e.equipStack(EquipmentSlot.OFFHAND, MaceBotManager.shielding ? new ItemStack(Items.SHIELD) : new ItemStack(Items.TOTEM_OF_UNDYING));
    }
}
