package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import java.util.List;
import java.util.UUID;

public class SerenadeItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID REACH_UUID = UUID.fromString("a9b5b2a1-9c41-4f91-a2d5-0d8c0c6c1a21");
    private static long clientParryUntil;
    public SerenadeItem(Properties properties) { super(Tiers.DIAMOND, 2, -1.44F, properties.durability(1561)); }
    public static void startClientParry(Player player) { clientParryUntil = player.level().getGameTime() + 8L; }
    public static boolean clientParryActive(Player player) { return player.level().getGameTime() < clientParryUntil; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player.getPersistentData().getLong("SerenadeParryUntil") > level.getGameTime())
            return InteractionResultHolder.sidedSuccess(stack, false);
        if (!CooldownToggle.isOnCooldown(player, this) && !level.isClientSide) {
            if (!SusloManager.trySpend(player, 30.0D, stack)) return InteractionResultHolder.fail(stack);
            player.getPersistentData().putLong("SerenadeParryUntil", level.getGameTime() + 8L);
            player.getPersistentData().putBoolean("SerenadeParryHit", false);
            player.getPersistentData().putBoolean("SerenadeParryCooldownSet", false);
        }
        if (level.isClientSide) startClientParry(player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withStyle(ChatFormatting.RED); }
    @Override public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) { return net.minecraft.world.item.UseAnim.NONE; }
    @Override public int getUseDuration(ItemStack stack) { return 0; }
    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category.canEnchant(this) || enchantment == GranatometMod.ARCANE.get()
                || enchantment == GranatometMod.APEX.get() || enchantment == GranatometMod.SUSLOVAR.get()
                || enchantment == GranatometMod.MEAT_MOUNTAIN.get();
    }
    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(slot));
        builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_UUID, "Serenade reach", 0.25D, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int cooldown = SusloManager.getApexCooldownTicks(40, stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "ПКМ: %.1f сусла | блок на 0.2 сек.", SusloManager.getEffectiveCost(30, stack))).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Перезарядка: %.1f сек. (при успешном парировании: %.1f сек.)", cooldown / 20.0D, SusloManager.getApexCooldownTicks(4, stack) / 20.0D)).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("ЛКМ в воздухе, глядя вниз под углом от 30°: рывок и усиленный удар.").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("В руке: Скорость II").withStyle(ChatFormatting.DARK_GRAY));
        int arcane = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ARCANE.get(), stack);
        int apex = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.APEX.get(), stack);
        if (arcane > 0) tooltip.add(Component.literal("Аркан: снижение затрат сусла " + Math.round((1-SusloManager.getEffectiveCost(30, stack)/30)*100) + "%").withStyle(ChatFormatting.DARK_PURPLE));
        if (apex > 0) tooltip.add(Component.literal("Апекс: снижение перезарядки " + Math.round((1-cooldown/40.0)*100) + "%").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
