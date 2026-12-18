package ru.example.granatomet;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class SusloemkostEnchantment extends Enchantment {
    public SusloemkostEnchantment() {
        super(Rarity.RARE, EnchantmentCategory.ARMOR,
                new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET});
    }
    @Override public int getMaxLevel() { return 3; }
    @Override public int getMinCost(int level) { return 12 + (level - 1) * 12; }
    @Override public int getMaxCost(int level) { return getMinCost(level) + 18; }
    @Override public boolean canEnchant(ItemStack stack) { return stack.getItem() instanceof ArmorItem; }
    @Override
    protected boolean checkCompatibility(Enchantment other) {
        boolean susloFamily = other instanceof SuslyariEnchantment
                || other instanceof SusloemkostEnchantment
                || other instanceof AsuslanEnchantment;
        return !susloFamily && super.checkCompatibility(other);
    }

}
