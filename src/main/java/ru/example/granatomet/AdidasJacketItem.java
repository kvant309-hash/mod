package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public class AdidasJacketItem extends ArmorItem {
    private static final java.util.UUID SPEED_ID = java.util.UUID.fromString("c6d1a80a-08a1-4f4b-8c11-000000000001");
    private final boolean malachite;

    public AdidasJacketItem(boolean malachite) {
        super(new JacketMaterial(malachite), Type.CHESTPLATE, new Item.Properties());
        this.malachite = malachite;
    }

    public boolean isMalachite() { return malachite; }

    @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level,
            java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (malachite) tooltip.add(net.minecraft.network.chat.Component.literal("тронуто малафитом, окрыляет")
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY, net.minecraft.ChatFormatting.ITALIC));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(slot));
        if (slot == EquipmentSlot.CHEST) {
            builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SPEED_ID,
                    "Adidas jacket speed", 0.10D, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        return builder.build();
    }

    @Override public boolean isEnchantable(net.minecraft.world.item.ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 15; }
    @Override public boolean canApplyAtEnchantingTable(net.minecraft.world.item.ItemStack stack, Enchantment enchantment) {
        if (enchantment == net.minecraft.world.item.enchantment.Enchantments.MENDING && !malachite) return false;
        if (enchantment == net.minecraft.world.item.enchantment.Enchantments.BLAST_PROTECTION) return false;
        return enchantment.category.canEnchant(this);
    }

    private record JacketMaterial(boolean malachite) implements ArmorMaterial {
        @Override public int getDurabilityForType(Type type) {
            return new int[]{13, 15, 16, 11}[type.getSlot().getIndex()] * (malachite ? 33 : 33);
        }
        @Override public int getDefenseForType(Type type) { return type == Type.CHESTPLATE ? (malachite ? 6 : 3) : 0; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.LEATHER); }
        @Override public String getName() { return malachite ? "granatomet:adidas_jacket_malachite" : "granatomet:adidas_jacket"; }
        @Override public float getToughness() { return 0.0F; }
        @Override public float getKnockbackResistance() { return 0.0F; }
    }
}
