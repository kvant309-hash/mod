package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

public class MeatHookItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID REACH_MODIFIER = UUID.fromString("f18a11c2-91d2-4c0d-b18d-54bbaf56d2a1");

    public MeatHookItem(Properties properties) {
        // 8 total attack damage (player base 1 + modifier 7), 30% slower than an iron sword.
        super(Tiers.IRON, 7, -2.88F, properties.durability(375));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(slot));
        builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_MODIFIER,
                "Meat hook extended reach", 0.5D, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!level.isClientSide && !CooldownToggle.isOnCooldown(player, this)) {
            if (!SusloManager.trySpend(player, 75.0D, held)) return InteractionResultHolder.fail(held);
            MeatHookProjectile hook = new MeatHookProjectile(GranatometMod.MEAT_HOOK_PROJECTILE.get(), level);
            net.minecraft.world.phys.Vec3 direction = player.getLookAngle().normalize();
            net.minecraft.world.phys.Vec3 origin = player.getEyePosition();
            hook.setOwner(player);
            hook.setOrigin(origin);
            hook.setOriginalStack(held.copy());
            hook.setHand(hand);
            hook.setLaunchSlot(hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : -1);
            hook.setPos(origin.add(direction.scale(0.65D)));
            hook.setOutboundDirection(direction);
            level.addFreshEntity(hook);
            player.setItemInHand(hand, new ItemStack(GranatometMod.HOOK_CHAIN.get()));
            level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8F, 1.2F);
            CooldownToggle.addCooldown(player, this, SusloManager.getApexCooldownTicks(200, held));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        double susloCost = SusloManager.getEffectiveCost(75.0D, stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Расход сусла: %.1f", susloCost))
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @Override
    public boolean isFoil(ItemStack stack) { return super.isFoil(stack); }

    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get();
    }
}
