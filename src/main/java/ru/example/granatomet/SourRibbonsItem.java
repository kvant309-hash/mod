package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import java.util.List;
import java.util.UUID;

public class SourRibbonsItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID REACH = UUID.fromString("6d3c2187-13ae-4a32-bfab-6b0d7b91ac41");
    public SourRibbonsItem(Properties properties) { super(Tiers.IRON, 8, -2.4F, properties.stacksTo(1).durability(2228)); }

    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.putAll(super.getDefaultAttributeModifiers(slot));
        b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Sour ribbons reach", 1.5D, AttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.getCooldowns().isOnCooldown(this)
                && SourRibbonsEntity.findOwned(level, player) == null) {
            SourRibbonsEntity tentacle = new SourRibbonsEntity(GranatometMod.SOUR_RIBBONS_ENTITY.get(), level);
            tentacle.setOwner(player);
            tentacle.setPos(player.getEyePosition().add(player.getLookAngle().scale(0.65D)));
            tentacle.setDeltaMovement(player.getLookAngle().normalize().scale(1.15D));
            if (!level.isClientSide) level.addFreshEntity(tentacle);
            player.startUsingItem(hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override public int getUseDuration(ItemStack stack) { return 72000; }

    @Override public void onUseTick(Level level, net.minecraft.world.entity.LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(level, player);
        if (tentacle == null || (!tentacle.isHoldingTarget() && !tentacle.isLatched())) return;
        // The cast is free; keeping either a mob or a block grapple active costs 20
        // suslo per second. Exhaustion is one of the explicit ways to release the rope.
        if (player.tickCount % 20 == 0 && !SusloManager.trySpend(player, 20.0D, stack)) {
            tentacle.releaseWithVelocity();
        }
    }

    @Override public void releaseUsing(ItemStack stack, Level level, net.minecraft.world.entity.LivingEntity entity, int timeLeft) {
        if (!level.isClientSide && entity instanceof Player player) {
            SourRibbonsEntity tentacle = SourRibbonsEntity.findOwned(level, player);
            if (tentacle != null) tentacle.releaseWithVelocity();
        }
    }

    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get();
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Ближняя атака: 9 магического урона.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("ПКМ: выпустить щупальце; удерживай для захвата.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Удержание моба или зацепа за блок: 20 сусла/сек.").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("ЛКМ: притянуть моба или себя к блоку; Shift+ЛКМ по слабой точке — атаковать её.").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Притянутая цель получает Замедление III на 5 секунд.").withStyle(ChatFormatting.DARK_GRAY));
    }
}