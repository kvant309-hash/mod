package ru.example.granatomet;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class SuslovarEnchantment extends Enchantment {
    public SuslovarEnchantment() {
        super(Rarity.RARE, EnchantmentCategory.WEAPON, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
    }
    @Override public int getMaxLevel() { return 5; }
    @Override public boolean isTreasureOnly() { return false; }
    @Override public int getMinCost(int level) { return 10 + (level - 1) * 10; }
    @Override public int getMaxCost(int level) { return getMinCost(level) + 18; }
    @Override public boolean canEnchant(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof ArterItem || stack.getItem() instanceof MalachiteGloveItem;
    }
    @Override public boolean checkCompatibility(Enchantment other) {
        return other != GranatometMod.MEAT_MOUNTAIN.get() && super.checkCompatibility(other);
    }
}
