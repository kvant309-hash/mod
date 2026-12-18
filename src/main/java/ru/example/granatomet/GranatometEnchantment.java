package ru.example.granatomet;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public class GranatometEnchantment extends Enchantment {
    public GranatometEnchantment() {
        super(Rarity.RARE, EnchantmentCategory.create("granatomet", item -> (item == GranatometMod.GRANATOMET.get() || item == GranatometMod.MALACHITE_GRANATOMET.get() || item == GranatometMod.FINSKIY_ICE.get())),
                new EquipmentSlot[]{EquipmentSlot.MAINHAND});
    }

    @Override
    public int getMaxLevel() {
        return 2;
    }

    @Override
    public int getMinCost(int level) {
        return 15;
    }

    @Override
    public int getMaxCost(int level) {
        return 35;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        return stack.is(GranatometMod.GRANATOMET.get()) || stack.is(GranatometMod.MALACHITE_GRANATOMET.get()) || stack.is(GranatometMod.FINSKIY_ICE.get());
    }
}
