package ru.example.granatomet;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class ApexEnchantment extends Enchantment {
    public ApexEnchantment() {
        super(Rarity.VERY_RARE, EnchantmentCategory.create("cooldown_items", item -> item instanceof CooldownEnchantedItem),
                new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
    }
    @Override public int getMaxLevel() { return 3; }
    @Override public boolean isTreasureOnly() { return true; }
    @Override public int getMinCost(int level) { return 20 + (level - 1) * 10; }
    @Override public int getMaxCost(int level) { return getMinCost(level) + 25; }
    @Override public boolean canEnchant(ItemStack stack) { return stack.getItem() instanceof CooldownEnchantedItem; }
    @Override public boolean checkCompatibility(Enchantment other) {
        return other != GranatometMod.ARCANE.get() && super.checkCompatibility(other);
    }
}
