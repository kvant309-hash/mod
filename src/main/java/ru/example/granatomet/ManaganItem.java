package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

public class ManaganItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final int USE_DURATION = 72000;

    public ManaganItem(Properties properties) { super(properties); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getDamageValue() >= stack.getMaxDamage() - 1) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override public int getUseDuration(ItemStack stack) { return USE_DURATION; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (level.isClientSide || !(user instanceof Player player)) return;
        int elapsed = USE_DURATION - remainingUseTicks;
        int interval = SusloManager.getEffectiveCooldownTicks(4, stack, player);
        if (elapsed > 0 && elapsed % interval == 0) {
            if (!SusloManager.trySpend(player, 4.0D, stack)) {
                player.stopUsingItem();
                return;
            }
            ManaganStreamEntity stream = new ManaganStreamEntity(GranatometMod.MANAGAN_STREAM.get(), level);
            stream.setOwner(player);
            stream.setPos(player.getX(), player.getEyeY() - 0.12D, player.getZ());
            stream.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 3.0F, 0.5F);
            level.addFreshEntity(stream);
        }
        if (elapsed > 0 && elapsed % 10 == 0) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
            if (stack.isEmpty()) player.stopUsingItem();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Зажмите ПКМ: очередь пастельно-зелёных струек").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("3 урона, тошнота II и отравление II на 3 сек.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Поток изнашивает предмет на 2 прочности в секунду.").withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.literal("Прочность: 1337").withStyle(ChatFormatting.DARK_GRAY));
    }
}
