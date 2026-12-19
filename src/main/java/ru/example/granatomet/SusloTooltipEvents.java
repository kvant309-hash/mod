package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class SusloTooltipEvents {
    private SusloTooltipEvents() {}
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        boolean fatRing = stack.is(GranatometMod.FAT_SORCERER_RING.get());
        boolean bastion = stack.is(GranatometMod.BASTION.get());
        double baseCost = SusloManager.getBaseCost(stack);
        boolean cooldownItem = stack.getItem() instanceof CooldownEnchantedItem;
        if (baseCost <= 0.0D && !fatRing && !bastion && !cooldownItem) return;
        event.getToolTip().removeIf(line -> {
            String value = line.getString().toLowerCase(Locale.ROOT);
            return value.startsWith("расход сусла:") || value.startsWith("расход маны:")
                    || value.contains("перезарядка") || value.startsWith("затраты:")
                    || (value.startsWith("пкм:") && value.contains("сусла"))
                    || value.contains("стоят 15 сусла") || value.contains("тратится 15 сусла")
                    || value.contains("сусла за") || value.contains("сусла/сек");
        });
        Player player = event.getEntity();
        double cost = fatRing ? SusloManager.getEffectiveCost(15.0D, ItemStack.EMPTY, player)
                : bastion ? SusloManager.getEffectiveCost(15.0D, ItemStack.EMPTY, player)
                : SusloManager.getEffectiveCost(baseCost, stack, player);
        int baseCooldown = fatRing ? 60 : SusloManager.getBaseCooldownTicks(stack);
        int cooldown = baseCooldown <= 0 ? 0 : (fatRing ? baseCooldown : SusloManager.getEffectiveCooldownTicks(baseCooldown, stack, player));
        if (stack.getItem() instanceof InfernoBladeItem) cost = SusloManager.getEffectiveCost(1.0D, stack, player) * 20.0D;
        String formattedCost = String.format(Locale.ROOT, "%.1f", cost);
        Component costLine = fatRing
                ? Component.translatable("tooltip.granatomet.stat.fat_ring_cost", formattedCost)
                : bastion ? Component.translatable("tooltip.granatomet.stat.bastion_cost", formattedCost)
                : stack.is(GranatometMod.MANAGAN.get())
                    ? Component.translatable("tooltip.granatomet.stat.suslo_cost_per_stream", formattedCost)
                    : stack.getItem() instanceof ManagawkItem
                    ? Component.translatable("tooltip.granatomet.stat.suslo_cost_per_axe", formattedCost)
                    : stack.getItem() instanceof InfernoBladeItem
                    ? Component.translatable("tooltip.granatomet.stat.suslo_cost_per_second", formattedCost)
                    : Component.translatable("tooltip.granatomet.stat.suslo_cost", formattedCost);
        if (baseCost > 0.0D || fatRing || bastion)
            event.getToolTip().add(costLine.copy().withStyle(ChatFormatting.DARK_GREEN));
        if (baseCost > 0.0D || fatRing || bastion || cooldownItem)
            event.getToolTip().add(Component.translatable("tooltip.granatomet.stat.cooldown",
                    String.format(Locale.ROOT, "%.2f", cooldown / 20.0D)).withStyle(ChatFormatting.AQUA));
        if (stack.is(GranatometMod.SERENADE.get())) {
            int parryCooldown = SusloManager.getEffectiveCooldownTicks(4, stack, player);
            event.getToolTip().add(Component.translatable("tooltip.granatomet.stat.parry_cooldown",
                    String.format(Locale.ROOT, "%.2f", parryCooldown / 20.0D)).withStyle(ChatFormatting.AQUA));
        }
    }
}
