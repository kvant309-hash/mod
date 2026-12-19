package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public class InfernoBladeItem extends SwordItem implements SusloEnchantedItem {
    public InfernoBladeItem(Properties properties) { super(Tiers.DIAMOND, 5.0F, -2.4F, properties.durability(2200)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override public int getUseDuration(ItemStack stack) { return 72000; }
    @Override public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        // 1 Suslo each game tick = 20 Suslo per second.
        if (!SusloManager.trySpend(player, 1.0D, stack)) { player.stopUsingItem(); return; }
        Vec3 direction = player.getLookAngle().normalize();
        Vec3 movement = direction.scale(0.35D); // 7 blocks/second at 20 ticks/second.
        AABB nextBox = player.getBoundingBox().move(movement);
        if (!level.noCollision(player, nextBox)) { player.stopUsingItem(); return; }
        player.setDeltaMovement(movement);
        player.hasImpulse = true;
        player.fallDistance = 0.0F;
        player.setNoGravity(true);
        var data = player.getPersistentData();
        if (!data.getBoolean("InfernoFlightActive")) {
            data.putBoolean("InfernoWasInvisible", player.isInvisible());
            data.putBoolean("InfernoFlightActive", true);
        }
        data.putBoolean("InfernoNoGravity", true);
        player.setInvisible(true);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY()+0.8D, player.getZ(), 24, 0.34D, 0.45D, 0.34D, 0.035D);
            server.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY()+0.8D, player.getZ(), 3, 0.24D, 0.3D, 0.24D, 0.0D);
        }
        AABB swept = player.getBoundingBox().minmax(player.getBoundingBox().move(movement)).inflate(0.45D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, swept, e -> e != player && e.isAlive())) {
            target.setSecondsOnFire(4);
        }
    }
    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player) {
            var data = player.getPersistentData();
            player.setNoGravity(false);
            player.setInvisible(data.getBoolean("InfernoWasInvisible"));
            data.remove("InfernoNoGravity");
            data.remove("InfernoFlightActive");
            data.remove("InfernoWasInvisible");
            player.setDeltaMovement(player.getDeltaMovement().scale(0.15D));
        }
    }
    @Override public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            target.setSecondsOnFire(6);
            int bx = target.blockPosition().getX(), by = target.blockPosition().getY(), bz = target.blockPosition().getZ();
            AABB pillar = new AABB(bx-1, by, bz-1, bx+1, by+4, bz+1);
            for (LivingEntity entity : attacker.level().getEntitiesOfClass(LivingEntity.class, pillar, e -> e.isAlive())) {
                entity.setSecondsOnFire(6);
                entity.setDeltaMovement(entity.getDeltaMovement().x, Math.max(entity.getDeltaMovement().y, 0.60D), entity.getDeltaMovement().z);
                entity.hasImpulse = true;
            }
            if (attacker.level() instanceof net.minecraft.server.level.ServerLevel server) {
                for (int dx=-1; dx<=0; dx++) for (int dz=-1; dz<=0; dz++) for (int dy=0; dy<4; dy++)
                    server.sendParticles(ParticleTypes.FLAME, bx+dx+0.5D, by+dy+0.45D, bz+dz+0.5D, 6, 0.08D, 0.10D, 0.08D, 0.025D);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }
    @Override public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if (entity instanceof Player player && !player.isUsingItem() && player.getPersistentData().getBoolean("InfernoFlightActive")) {
            var data = player.getPersistentData();
            player.setNoGravity(false);
            player.setInvisible(data.getBoolean("InfernoWasInvisible"));
            data.remove("InfernoNoGravity");
            data.remove("InfernoFlightActive");
            data.remove("InfernoWasInvisible");
        }
        super.inventoryTick(stack, level, entity, slot, selected);
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Урон: 4,5 сердца · Скорость атаки: как у меча").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("ПКМ: полёт облаком огня, 20 сусла/сек.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Удары создают огненные столпы 2×2×4.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Адская группа: ифриты, пиглины, хоглины, магма-кубы, визер-скелеты.").withStyle(ChatFormatting.DARK_RED));
    }
}
