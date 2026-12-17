package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import java.util.List;

public class DuneSabreItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    public DuneSabreItem(Properties properties) { super(Tiers.DIAMOND, 5, -1.92F, properties.durability(1561)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && !CooldownToggle.isOnCooldown(player, this)) {
            if (!SusloManager.trySpend(player, 50.0D, stack)) return InteractionResultHolder.fail(stack);
            DuneSabreEvents.activate(player, level);
            CooldownToggle.addCooldown(player, this, SusloManager.getApexCooldownTicks(200, stack));
            level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.8F, 0.7F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withStyle(ChatFormatting.RED); }
    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category.canEnchant(this)
                || enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get()
                || enchantment == GranatometMod.SUSLOVAR.get() || enchantment == GranatometMod.MEAT_MOUNTAIN.get();
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int arcane = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ARCANE.get(), stack);
        int apex = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.APEX.get(), stack);
        double cost = SusloManager.getEffectiveCost(50.0D, stack);
        int cooldown = SusloManager.getApexCooldownTicks(200, stack);
        tooltip.add(Component.literal("ПКМ: песчаный торнадо, взрыв через 3 сек.").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Затраты: %.1f сусла", cost)).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Перезарядка: %.1f сек.", cooldown / 20.0D)).withStyle(ChatFormatting.DARK_GRAY));
        if (arcane > 0) tooltip.add(Component.literal("Аркан: снижение затрат сусла " + (int)Math.round((1.0D-cost/50.0D)*100) + "%").withStyle(ChatFormatting.DARK_PURPLE));
        if (apex > 0) tooltip.add(Component.literal("Апекс: снижение перезарядки " + (int)Math.round((1.0D-cooldown/200.0D)*100) + "%").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
