package ru.example.granatomet;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class AsuslanEnchantment extends Enchantment {
    public AsuslanEnchantment() {
        super(Rarity.VERY_RARE, EnchantmentCategory.ARMOR,
                new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET});
    }
    @Override public int getMaxLevel() { return 3; }
    @Override public int getMinCost(int level) { return 18 + (level - 1) * 15; }
    @Override public int getMaxCost(int level) { return getMinCost(level) + 22; }
    @Override public boolean canEnchant(ItemStack stack) { return stack.getItem() instanceof ArmorItem; }
    @Override
    protected boolean checkCompatibility(Enchantment other) {
        boolean susloFamily = other instanceof SuslyariEnchantment
                || other instanceof SusloemkostEnchantment
                || other instanceof AsuslanEnchantment;
        return !susloFamily && super.checkCompatibility(other);
    }

}
