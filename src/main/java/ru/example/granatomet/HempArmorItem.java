package ru.example.granatomet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
public class HempArmorItem extends ArmorItem {
 private static final ArmorMaterial MATERIAL=new ArmorMaterial(){
  public int getDurabilityForType(Type type){return new int[]{13,15,16,11}[type.getSlot().getIndex()]*15;}
  public int getDefenseForType(Type type){return new int[]{1,3,2,1}[type.getSlot().getIndex()];}
  public int getEnchantmentValue(){return 12;}
  public SoundEvent getEquipSound(){return SoundEvents.ARMOR_EQUIP_LEATHER;}
  public Ingredient getRepairIngredient(){return Ingredient.of(GranatometMod.HEMP_CLOTH.get());}
  public String getName(){return "granatomet:hemp_cloth";}
  public float getToughness(){return 0.0F;}
  public float getKnockbackResistance(){return 0.0F;}
 };
 public HempArmorItem(Type type,Item.Properties properties){super(MATERIAL,type,properties);}
 @Override public boolean isValidRepairItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemStack repair){return repair.is(GranatometMod.HEMP_CLOTH.get())||super.isValidRepairItem(stack,repair);}
}
