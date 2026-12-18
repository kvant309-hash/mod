package ru.example.granatomet;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
public class MeatMountainEnchantment extends Enchantment {
    public MeatMountainEnchantment() { super(Rarity.RARE, EnchantmentCategory.WEAPON, new EquipmentSlot[]{EquipmentSlot.MAINHAND}); }
    @Override public int getMaxLevel() { return 4; }
    @Override public boolean isTreasureOnly() { return true; }
    @Override public int getMinCost(int level) { return 15 + (level-1)*12; }
    @Override public int getMaxCost(int level) { return getMinCost(level)+25; }
    @Override public boolean canEnchant(ItemStack stack) { return stack.getItem() instanceof SwordItem || stack.getItem() instanceof ArterItem || stack.getItem() instanceof MalachiteGloveItem; }
    @Override public boolean checkCompatibility(Enchantment other) {
        return other != GranatometMod.SUSLOVAR.get() && super.checkCompatibility(other);
    }
}
