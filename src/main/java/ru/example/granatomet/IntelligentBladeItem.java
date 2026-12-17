package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import java.util.List;

public class IntelligentBladeItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    public IntelligentBladeItem(Properties properties) { super(Tiers.DIAMOND, 3, -2.4F, properties.durability(1561)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!CooldownToggle.isOnCooldown(player, this) && !level.isClientSide) {
            if (!SusloManager.trySpend(player, 30.0D, stack)) return InteractionResultHolder.fail(stack);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32.0D),
                    e -> e != player && e.isAlive() && player.distanceToSqr(e) <= 1024.0D && e.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER && !e.isAlliedTo(player))) {
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 60, 0));
            }
            CooldownToggle.addCooldown(player, this, SusloManager.getApexCooldownTicks(160, stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category.canEnchant(this) || enchantment == GranatometMod.ARCANE.get()
                || enchantment == GranatometMod.APEX.get() || enchantment == GranatometMod.SUSLOVAR.get()
                || enchantment == GranatometMod.MEAT_MOUNTAIN.get();
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int cooldown = SusloManager.getApexCooldownTicks(160, stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "ПКМ: %.1f сусла", SusloManager.getEffectiveCost(30, stack))).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Подсветка: 3 сек. | Перезарядка: %.1f сек.", cooldown / 20.0D)).withStyle(ChatFormatting.DARK_GRAY));
        int arcane = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ARCANE.get(), stack);
        int apex = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.APEX.get(), stack);
        if (arcane > 0) tooltip.add(Component.literal("Аркан: снижение затрат сусла " + Math.round((1-SusloManager.getEffectiveCost(30, stack)/30)*100) + "%").withStyle(ChatFormatting.DARK_PURPLE));
        if (apex > 0) tooltip.add(Component.literal("Апекс: снижение перезарядки " + Math.round((1-cooldown/160.0)*100) + "%").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
