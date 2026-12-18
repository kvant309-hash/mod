package ru.example.granatomet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import java.util.List;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
public class WitherStaffItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    public WitherStaffItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (CooldownToggle.isOnCooldown(player, this)) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) {
            if (!SusloManager.trySpend(player, 60.0D, stack)) return InteractionResultHolder.fail(stack);
            Vec3 look = player.getLookAngle().normalize();
            WitherSkull skull = new WitherSkull(level, player, look.x, look.y, look.z);
            MagicDamage.mark(skull);
            skull.getPersistentData().putBoolean("GranatometWitherStaffSkull", true);
            skull.setPos(player.getEyePosition().add(look.scale(0.8)));
            skull.setNoGravity(true);
            level.addFreshEntity(skull);
            if (!player.getAbilities().instabuild) stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            CooldownToggle.addCooldown(player, this, SusloManager.getApexCooldownTicks(5, stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        double susloCost = SusloManager.getEffectiveCost(60.0D, stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Расход сусла: %.1f", susloCost))
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get();
    }
    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(GranatometMod.WITHER_RIB.get());
    }
}
