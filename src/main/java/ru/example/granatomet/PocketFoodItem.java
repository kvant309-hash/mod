package ru.example.granatomet;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PocketFoodItem extends Item {
    private final boolean energyDrink;

    public PocketFoodItem(boolean energyDrink) {
        super(new Item.Properties().stacksTo(16).food(energyDrink
                ? new FoodProperties.Builder().nutrition(3).saturationMod(0.3F).alwaysEat().build()
                : new FoodProperties.Builder().nutrition(8).saturationMod(0.8F).meat().build()));
        this.energyDrink = energyDrink;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide) {
            if (energyDrink) {
                entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.JUMP, 400, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 50, 0));
            } else {
                entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0));
            }
        }
        return result;
    }
}
