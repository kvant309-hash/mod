package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;

public class ArterItem extends SwordItem implements SusloEnchantedItem {
    private static final UUID REACH_ID = UUID.fromString("a6d2e920-8d16-4f4c-9a11-000000000041");
    private static final String KILLS = "ArterKills";
    private static final String DAMAGE_LEVEL = "ArterDamageLevel";
    public ArterItem(Properties properties) { super(Tiers.DIAMOND, -1, -0.8F, properties.stacksTo(1).durability(1561)); }

    public static int kills(ItemStack stack) { return stack.getOrCreateTag().getInt(KILLS); }
    public static int damageLevel(ItemStack stack) { return stack.getOrCreateTag().getInt(DAMAGE_LEVEL); }
    public static double dropletDamage(ItemStack stack) { return 1.0D + 0.2D * damageLevel(stack); }
    public static int nextThreshold(ItemStack stack) {
        double damage = dropletDamage(stack);
        return (int)Math.ceil(Math.pow(damage + 3.0D, 2.0D));
    }
    public static int totalNextKill(ItemStack stack) {
        return stack.getOrCreateTag().getInt("ArterNextTotal") == 0 ? nextThreshold(stack) : stack.getOrCreateTag().getInt("ArterNextTotal");
    }
    public static void recordMeleeKill(ItemStack stack) {
        var tag = stack.getOrCreateTag();
        int count = tag.getInt(KILLS) + 1;
        tag.putInt(KILLS, count);
        int next = totalNextKill(stack);
        while (count >= next) {
            tag.putInt(DAMAGE_LEVEL, tag.getInt(DAMAGE_LEVEL) + 1);
            next += nextThreshold(stack);
        }
        tag.putInt("ArterNextTotal", next);
    }

    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withStyle(ChatFormatting.RED); }

    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(slot));
        if (slot == EquipmentSlot.MAINHAND) builder.put(ForgeMod.ENTITY_REACH.get(),
                new AttributeModifier(REACH_ID, "Arter reduced reach", -1.0D, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (!SusloManager.trySpend(player, 5.0D, stack)) return InteractionResultHolder.fail(stack);
            // Direct health subtraction bypasses armor, resistance and other damage modifiers.
            player.setHealth(Math.max(0.0F, player.getHealth() - 1.0F));
            if (player.getHealth() <= 0.0F) player.die(level.damageSources().generic());
            Vec3 look = player.getLookAngle().normalize();
            Vec3 right = new Vec3(0.0D, 1.0D, 0.0D).cross(look);
            if (right.lengthSqr() < 1.0E-6D) right = new Vec3(1.0D, 0.0D, 0.0D);
            right = right.normalize();
            Vec3 up = look.cross(right).normalize();
            // Three launch points form a small triangle in the plane perpendicular to the view direction.
            double[][] spread = {{-0.14D, -0.08D}, {0.14D, -0.08D}, {0.0D, 0.16D}};
            Vec3 origin = new Vec3(player.getX(), player.getEyeY() - 0.1D, player.getZ());
            for (int i = 0; i < 3; i++) {
                ArterProjectile projectile = new ArterProjectile(GranatometMod.ARTER_PROJECTILE.get(), level);
                projectile.setOwner(player);
                projectile.setDamage(dropletDamage(stack));
                projectile.setMeatMountainLevel(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.MEAT_MOUNTAIN.get(), stack));
                projectile.setSuslovarLevel(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.SUSLOVAR.get(), stack));
                projectile.setCurveSeed(level.random.nextFloat() * 6.28318F);
                projectile.setCurveAmplitude(0.07D + level.random.nextDouble() * 0.48D);
                projectile.setDeltaMovement(look.scale(0.4D));
                Vec3 spawn = origin.add(right.scale(spread[i][0])).add(up.scale(spread[i][1]));
                projectile.setPos(spawn.x, spawn.y, spawn.z);
                level.addFreshEntity(projectile);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 14; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.SUSLOVAR.get()
                || enchantment == Enchantments.UNBREAKING || enchantment == Enchantments.MENDING;
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Урон капель: %.1f", dropletDamage(stack))).withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("Убийства: " + kills(stack) + "/" + totalNextKill(stack)).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("ПКМ: 3 самонаводящиеся капли, 5 сусла и ½ сердца").withStyle(ChatFormatting.DARK_GRAY));
    }
}
